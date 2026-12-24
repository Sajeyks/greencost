package io.github.sajeyks.greencost.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.sajeyks.greencost.core.designsystem.component.GcBottomBarItem
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.model.AppLink
import io.github.sajeyks.greencost.feature.insights.navigation.InsightsRoute
import io.github.sajeyks.greencost.feature.insights.navigation.insightsScreen
import io.github.sajeyks.greencost.feature.onboarding.navigation.OnboardingGraph
import io.github.sajeyks.greencost.feature.onboarding.navigation.onboardingGraph
import io.github.sajeyks.greencost.feature.settings.navigation.SettingsRoute
import io.github.sajeyks.greencost.feature.settings.navigation.settingsScreen
import io.github.sajeyks.greencost.feature.timeline.navigation.timelineScreen
import io.github.sajeyks.greencost.feature.transactions.navigation.navigateToTransactions
import io.github.sajeyks.greencost.feature.transactions.navigation.transactionsScreen
import io.github.sajeyks.greencost.feature.update.UpdateSheetHost
import io.github.sajeyks.greencost.feature.wrapped.navigation.navigateToWrapped
import io.github.sajeyks.greencost.feature.wrapped.navigation.wrappedHubScreen
import io.github.sajeyks.greencost.feature.wrapped.navigation.wrappedScreen

/**
 * The only place features meet. Each feature contributes its own screens; this wires their
 * callbacks to each other, draws the bottom bar on the four tabs, and follows notification links.
 */
@Composable
fun GreenCostNavHost(startWithOnboarding: Boolean, link: AppLink?, onLinkHandled: () -> Unit) {
    val navController = rememberNavController()
    var updateRequested by rememberSaveable { mutableStateOf(false) }
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val tab = TopTab.entries.firstOrNull { destination.isOn(it) }
    val inOnboarding = destination?.hierarchy()?.any { it.hasRoute(OnboardingGraph::class) } ?: startWithOnboarding

    LaunchedEffect(link, entry != null) {
        if (link == null || entry == null) return@LaunchedEffect
        if (!inOnboarding) {
            when (link) {
                AppLink.Insights -> navController.navigateToTab(TopTab.INSIGHTS)
                is AppLink.Wrapped -> navController.navigateToWrapped(link.year?.let(WrappedPeriod::OfYear) ?: WrappedPeriod.AllTime) { launchSingleTop = true }
                AppLink.Update -> updateRequested = true
            }
        }
        onLinkHandled()
    }

    Column(Modifier.fillMaxSize().background(GcTheme.colors.background)) {
        NavHost(
            navController = navController,
            startDestination = if (startWithOnboarding) OnboardingGraph else InsightsRoute,
            // With the bar showing, screens shouldn't pad for the navigation bar themselves.
            modifier = Modifier.weight(1f).then(if (tab != null) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
        ) {
            onboardingGraph(
                navController = navController,
                onFinished = { playWrapped ->
                    navController.navigate(InsightsRoute) {
                        popUpTo<OnboardingGraph> { inclusive = true }
                        launchSingleTop = true
                    }
                    // Insights sits underneath, so closing the stories lands there.
                    if (playWrapped) navController.navigateToWrapped(WrappedPeriod.AllTime)
                },
            )
            wrappedHubScreen(onPlay = { navController.navigateToWrapped(it) { launchSingleTop = true } })
            wrappedScreen(onClose = { navController.popBackStack() })
            insightsScreen(
                onSeeAllFees = { navController.navigateToTransactions() },
                onAddStatement = { navController.navigateToTab(TopTab.SETTINGS, SettingsRoute(addStatement = true)) },
            )
            timelineScreen(
                onOpenMonth = { navController.navigateToTransactions(it) },
                onPlayWrapped = { navController.navigateToWrapped(it) { launchSingleTop = true } },
                onPickYear = { navController.navigateToTab(TopTab.WRAPPED) },
                onAddStatement = { navController.navigateToTab(TopTab.SETTINGS, SettingsRoute(addStatement = true)) },
            )
            transactionsScreen(onBack = { navController.popBackStack() })
            settingsScreen(
                onDataDeleted = {
                    navController.navigate(OnboardingGraph) { popUpTo(navController.graph.id) { inclusive = true } }
                },
                onUpdateAvailable = { updateRequested = true },
                // Fresh, so the finished import isn't saved and brought back with its file picker.
                onOpenTimeline = { navController.navigateToTab(TopTab.TIMELINE, fresh = true) },
            )
        }
        if (tab != null) BottomBar(tab) { navController.navigateToTab(it) }
    }

    if (!inOnboarding) UpdateSheetHost(requested = updateRequested, onClosed = { updateRequested = false })
}

@Composable
private fun BottomBar(current: TopTab, onSelect: (TopTab) -> Unit) {
    val c = GcTheme.colors
    Column(Modifier.fillMaxWidth().background(c.surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp)) {
            TopTab.entries.forEach { tab ->
                GcBottomBarItem(tab.label, tab.icon, selected = tab == current, onClick = { onSelect(tab) })
            }
        }
    }
}

private fun NavDestination?.isOn(tab: TopTab): Boolean =
    this?.hierarchy()?.any { it.hasRoute(tab.routeClass) } == true

private fun NavDestination.hierarchy(): Sequence<NavDestination> = generateSequence(this) { it.parent }

/** Tabs keep their own state and never stack: Insights is always the root. */
/** [fresh]: start the tab anew and drop the current tab's saved state (used after a one-off flow). */
private fun NavController.navigateToTab(tab: TopTab, route: Any = tab.route, fresh: Boolean = route != tab.route) {
    navigate(route) {
        popUpTo<InsightsRoute> { saveState = !fresh }
        launchSingleTop = true
        restoreState = !fresh
    }
}
