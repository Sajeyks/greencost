package io.github.sajeyks.greencost.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.feature.insights.navigation.InsightsRoute
import io.github.sajeyks.greencost.feature.settings.navigation.SettingsRoute
import io.github.sajeyks.greencost.feature.timeline.navigation.TimelineRoute
import io.github.sajeyks.greencost.feature.wrapped.navigation.WrappedHubRoute
import kotlin.reflect.KClass

/** The bottom bar, in the design's order. */
enum class TopTab(val label: String, val icon: ImageVector, val routeClass: KClass<*>, val route: Any) {
    WRAPPED("Wrapped", GcIcons.Wrapped, WrappedHubRoute::class, WrappedHubRoute),
    INSIGHTS("Insights", GcIcons.Insights, InsightsRoute::class, InsightsRoute),
    TIMELINE("Timeline", GcIcons.Timeline, TimelineRoute::class, TimelineRoute),
    SETTINGS("Settings", GcIcons.Settings, SettingsRoute::class, SettingsRoute()),
}
