package io.github.sajeyks.greencost.feature.wrapped

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcChip
import io.github.sajeyks.greencost.core.designsystem.component.GcEyebrow
import io.github.sajeyks.greencost.core.designsystem.component.GcHeader
import io.github.sajeyks.greencost.core.designsystem.component.GcHeroCard
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.component.GcSectionTitle
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.insights.WrappedPeriod

/** The Wrapped tab: All-time first, then each year that has opened. */
@Composable
internal fun WrappedHubScreen(onPlay: (WrappedPeriod) -> Unit, viewModel: WrappedHubViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = GcTheme.colors
    GcScreen {
        GcHeader("Wrapped", eyebrow = "Your M-Pesa costs as a story")
        if (state.loading) return@GcScreen
        if (state.entries.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Nothing to wrap yet", style = GcTheme.type.title, color = c.text)
            Text("Your Wrapped appears once GreenCost has found M-Pesa transactions.", style = GcTheme.type.body, color = c.text2)
            return@GcScreen
        }
        GcHeroCard {
            GcEyebrow("All time", color = c.onHero2)
            Text("Every fee, from your first M-Pesa message to today.", style = GcTheme.type.heading, color = c.onHero)
            Text("Six short stories, made to share. Amounts can be hidden.", style = GcTheme.type.bodySmall, color = c.onHero2)
            Spacer(Modifier.height(4.dp))
            GcPrimaryButton("Play my Wrapped", onClick = { onPlay(WrappedPeriod.AllTime) })
        }
        val years = state.entries.filter { it.period is WrappedPeriod.OfYear }
        if (years.isNotEmpty() || state.lockedYear != null) {
            GcCard {
                GcSectionTitle("By year")
                years.forEach { entry ->
                    val year = (entry.period as WrappedPeriod.OfYear).year
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = GcDimens.touchTarget)
                            .clip(RoundedCornerShape(GcDimens.radiusControl))
                            .background(c.surface2)
                            .clickable(role = Role.Button, onClickLabel = "Play $year Wrapped") { onPlay(entry.period) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("$year", style = GcTheme.type.heading, color = c.text, modifier = Modifier.weight(1f))
                        if (entry.inProgress) GcChip("So far")
                        Text("Play", style = GcTheme.type.button, color = c.greenText)
                    }
                }
                state.lockedYear?.let {
                    Text("Your $it Wrapped opens on 1 December. You’ll get a notification.", style = GcTheme.type.caption, color = c.text2)
                }
            }
        }
    }
}
