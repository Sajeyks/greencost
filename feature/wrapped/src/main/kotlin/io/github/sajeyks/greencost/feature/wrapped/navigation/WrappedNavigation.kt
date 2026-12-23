package io.github.sajeyks.greencost.feature.wrapped.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.composable
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.feature.wrapped.WrappedHubScreen
import io.github.sajeyks.greencost.feature.wrapped.WrappedScreen
import kotlinx.serialization.Serializable

/** The Wrapped tab. */
@Serializable data object WrappedHubRoute

/** The story player. [year] null = All-time Wrapped. */
@Serializable data class WrappedRoute(val year: Int? = null) {
    val period: WrappedPeriod get() = year?.let(WrappedPeriod::OfYear) ?: WrappedPeriod.AllTime
}

fun WrappedPeriod.toRoute() = WrappedRoute((this as? WrappedPeriod.OfYear)?.year)

fun NavController.navigateToWrapped(period: WrappedPeriod, builder: NavOptionsBuilder.() -> Unit = {}) =
    navigate(period.toRoute(), builder)

fun NavGraphBuilder.wrappedHubScreen(onPlay: (WrappedPeriod) -> Unit) {
    composable<WrappedHubRoute> { WrappedHubScreen(onPlay = onPlay) }
}

/** @param onClose leaves the stories; also used after the last story. */
fun NavGraphBuilder.wrappedScreen(onClose: () -> Unit) {
    composable<WrappedRoute> { WrappedScreen(onClose = onClose) }
}
