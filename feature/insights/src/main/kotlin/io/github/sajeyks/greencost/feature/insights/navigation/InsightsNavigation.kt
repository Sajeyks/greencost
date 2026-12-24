package io.github.sajeyks.greencost.feature.insights.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.sajeyks.greencost.feature.insights.InsightsScreen
import kotlinx.serialization.Serializable

@Serializable data object InsightsRoute

/** The Insights tab. [onSeeAllFees] opens the full list of transactions. */
fun NavGraphBuilder.insightsScreen(onSeeAllFees: () -> Unit, onAddStatement: () -> Unit) {
    composable<InsightsRoute> { InsightsScreen(onSeeAllFees = onSeeAllFees, onAddStatement = onAddStatement) }
}
