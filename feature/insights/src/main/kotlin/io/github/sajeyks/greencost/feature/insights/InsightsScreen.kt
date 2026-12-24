package io.github.sajeyks.greencost.feature.insights

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcChip
import io.github.sajeyks.greencost.core.designsystem.component.GcHeader
import io.github.sajeyks.greencost.core.designsystem.component.GcIconButton
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.component.GcSegmented
import io.github.sajeyks.greencost.core.designsystem.component.GcSecondaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcTextButton
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.insights.DashboardRange
import io.github.sajeyks.greencost.core.share.ShareCards
import io.github.sajeyks.greencost.core.share.ShareSheet
import io.github.sajeyks.greencost.core.ui.Format
import java.time.LocalDate

@Composable
internal fun InsightsScreen(onSeeAllFees: () -> Unit, onAddStatement: () -> Unit, viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sharing by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val ready = state as? InsightsUiState.Ready

    GcScreen {
        GcHeader(
            title = "Your fees",
            eyebrow = ready?.let { "Tracking since ${Format.date(it.dashboard.trackingSince)}" },
        ) {
            if (ready?.refreshing == true || (state as? InsightsUiState.Empty)?.refreshing == true) GcChip("Updating…")
            if (ready != null) GcIconButton(GcIcons.Share, "Share your fees", onClick = { sharing = true })
        }
        when (val s = state) {
            InsightsUiState.Loading -> Unit
            is InsightsUiState.Empty -> Empty()
            is InsightsUiState.Ready -> {
                val d = s.dashboard
                GcSegmented(DashboardRange.entries, d.range, { rangeTab(it, d.end) }, viewModel::selectRange)
                if (s.showNotificationsNudge) NotificationsNudge(onDismiss = viewModel::dismissNotificationsNudge)
                if (s.showStatementNudge) StatementNudge(d.trackingSince, onAddStatement, onDismiss = viewModel::dismissStatementNudge)
                FeesHero(d)
                RatioTiles(d)
                FeesChart(d)
                if (d.categories.isNotEmpty()) WhereFeesCameFrom(d.categories)
                if (d.summary.fuliza.timesUsed > 0) FulizaCard(d.summary.fuliza)
                if (!d.savings.isEmpty) SavingsCard(d.savings)
                if (d.latestFees.isNotEmpty()) LatestFees(d.latestFees, onSeeAllFees)
                if (sharing) ShareSheet(card = ShareCards.forDashboard(d), onDismiss = { sharing = false })
            }
        }
    }
}

private fun rangeTab(r: DashboardRange, today: LocalDate) = when (r) {
    DashboardRange.DAYS_30 -> "30D"
    DashboardRange.MONTHS_6 -> "6M"
    DashboardRange.THIS_YEAR -> "${today.year}"
    DashboardRange.ALL -> "All"
}

@Composable
private fun Empty() {
    Spacer(Modifier.height(24.dp))
    Text("Nothing to add up yet", style = GcTheme.type.title, color = GcTheme.colors.text)
    Text(
        "When M-Pesa messages arrive, GreenCost adds their fees here. You can also add a PDF statement from the Timeline.",
        style = GcTheme.type.body,
        color = GcTheme.colors.text2,
    )
}

/** Android 13+ asks before an app may notify. Shown once, until turned on or waved away. */
/** Less than a year of records: a PDF statement can bring in the older fees. Closed for good with "Not now". */
@Composable
private fun StatementNudge(since: LocalDate, onAdd: () -> Unit, onDismiss: () -> Unit) {
    val c = GcTheme.colors
    GcCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            androidx.compose.material3.Icon(GcIcons.File, contentDescription = null, tint = c.greenText)
            Text("Count your older fees too", style = GcTheme.type.heading, color = c.text)
        }
        Text(
            "Your M-Pesa messages only go back to ${Format.monthYear(since)}. Add a PDF statement to count the fees from before then.",
            style = GcTheme.type.bodySmall,
            color = c.text2,
        )
        Text(
            "Request one in the M-Pesa app or on *334#. It comes by email, with its password by SMS.",
            style = GcTheme.type.caption,
            color = c.text2,
        )
        GcSecondaryButton("Add statement", onClick = onAdd, modifier = Modifier.fillMaxWidth())
        GcTextButton("Not now", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun NotificationsNudge(onDismiss: () -> Unit) {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        onDismiss()
    }
    if (granted) return
    val c = GcTheme.colors
    GcCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            androidx.compose.material3.Icon(GcIcons.Bell, contentDescription = null, tint = c.greenText)
            Text("Get your monthly recap", style = GcTheme.type.heading, color = c.text)
        }
        Text(
            "A note on the 1st with last month’s fees, and one when your year’s Wrapped is ready. Nothing else.",
            style = GcTheme.type.bodySmall,
            color = c.text2,
        )
        GcPrimaryButton("Turn on notifications", onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) })
        GcTextButton("Not now", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}
