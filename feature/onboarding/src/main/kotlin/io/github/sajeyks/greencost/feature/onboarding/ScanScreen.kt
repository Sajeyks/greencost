package io.github.sajeyks.greencost.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.data.ScanState
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcEyebrow
import io.github.sajeyks.greencost.core.designsystem.component.GcHeroCard
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcProgressBar
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.ui.Format

@Composable
internal fun ScanScreen(
    onFoundMessages: () -> Unit,
    onNoMessages: () -> Unit,
    onNoPermission: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.scanState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (state !is ScanState.Scanning) viewModel.startScan() }
    LaunchedEffect(state) {
        // Read the live value: startScan() has already replaced any older "Done" (say, from a
        // background check before the data was deleted), which must not decide where this goes.
        when (val s = viewModel.scanState.value) {
            is ScanState.Done -> if (s.mpesaMessages == 0) onNoMessages() else onFoundMessages()
            ScanState.NoPermission -> onNoPermission()
            else -> Unit
        }
    }
    val scanning = state as? ScanState.Scanning
    val failed = state as? ScanState.Failed
    GcScreen(
        bottomBar = failed?.let { { GcPrimaryButton("Try again", onClick = viewModel::startScan) } },
    ) {
        Spacer(Modifier.height(24.dp))
        GcEyebrow("Reading your messages")
        Text(
            if (failed != null) "Reading stopped" else "Reading M-Pesa messages",
            style = GcTheme.type.title,
            color = GcTheme.colors.text,
        )
        if (failed != null) {
            Text(failed.message, style = GcTheme.type.body, color = GcTheme.colors.text2)
            return@GcScreen
        }
        GcHeroCard {
            GcEyebrow("Fees found so far", color = GcTheme.colors.onHero2)
            Text(
                Format.ksh(scanning?.feesFound ?: io.github.sajeyks.greencost.core.model.Money.ZERO),
                style = GcTheme.type.numberLarge,
                color = GcTheme.colors.onHero,
            )
            Text(
                "across ${Format.count(scanning?.transactionsFound ?: 0)} transactions",
                style = GcTheme.type.bodySmall,
                color = GcTheme.colors.onHero2,
            )
            Spacer(Modifier.height(8.dp))
            GcProgressBar(scanning?.fraction ?: 0f, track = GcTheme.colors.heroInset)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    scanning?.reachedDate?.let { "Read up to ${Format.monthYear(it)}" } ?: "Starting from your oldest message",
                    style = GcTheme.type.caption,
                    color = GcTheme.colors.onHero2,
                )
                Text("${((scanning?.fraction ?: 0f) * 100).toInt()}%", style = GcTheme.type.numberSmall, color = GcTheme.colors.onHero)
            }
        }
        val recent = scanning?.recent.orEmpty()
        if (recent.isNotEmpty()) {
            GcCard {
                GcEyebrow("Just read")
                recent.forEachIndexed { i, tx ->
                    if (i > 0) HorizontalDivider(color = GcTheme.colors.border)
                    RecentRow(tx)
                }
            }
        }
        Text(
            "You can leave this screen; reading carries on. For years older than your SMS inbox, you’ll be able to add an M-Pesa PDF statement later.",
            style = GcTheme.type.caption,
            color = GcTheme.colors.text2,
        )
    }
}

@Composable
private fun RecentRow(tx: Transaction) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            tx.counterparty?.name ?: tx.kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
            style = GcTheme.type.bodySmall,
            color = GcTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(Format.ksh(tx.amount), style = GcTheme.type.numberSmall, color = GcTheme.colors.text)
        Text(
            tx.fee?.let { "fee ${Format.ksh(it, showCents = it.cents % 100 != 0L)}" } ?: "free",
            style = GcTheme.type.numberSmall,
            color = GcTheme.colors.feeText,
        )
    }
}
