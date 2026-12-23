package io.github.sajeyks.greencost.feature.timeline.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.feature.timeline.TimelineScreen
import kotlinx.serialization.Serializable
import java.time.YearMonth

@Serializable data object TimelineRoute

/**
 * The Timeline tab.
 * @param onOpenMonth a heatmap cell was tapped: show that month's transactions.
 * @param onAddStatement the "fill the gap" prompt: go to PDF import.
 */
fun NavGraphBuilder.timelineScreen(
    onOpenMonth: (YearMonth) -> Unit,
    onPlayWrapped: (WrappedPeriod) -> Unit,
    onPickYear: () -> Unit,
    onAddStatement: () -> Unit,
) {
    composable<TimelineRoute> { TimelineScreen(onOpenMonth, onPlayWrapped, onPickYear, onAddStatement) }
}
