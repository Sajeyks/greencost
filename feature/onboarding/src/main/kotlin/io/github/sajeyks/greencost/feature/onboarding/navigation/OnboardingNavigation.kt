package io.github.sajeyks.greencost.feature.onboarding.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import io.github.sajeyks.greencost.feature.onboarding.DeniedScreen
import io.github.sajeyks.greencost.feature.onboarding.NoMessagesScreen
import io.github.sajeyks.greencost.feature.onboarding.ReadyScreen
import io.github.sajeyks.greencost.feature.onboarding.ScanScreen
import io.github.sajeyks.greencost.feature.onboarding.WelcomeScreen
import kotlinx.serialization.Serializable

/** The first-run flow: ask for SMS access, read the inbox, show what was found. */
@Serializable data object OnboardingGraph

@Serializable internal data object WelcomeRoute
@Serializable internal data object DeniedRoute
@Serializable internal data object ScanRoute
@Serializable internal data object NoMessagesRoute
@Serializable internal data object ReadyRoute

/**
 * @param onFinished called once the user leaves the flow; onboarding is already marked complete.
 * [playWrapped] is true when they chose to watch their All-time Wrapped first.
 */
fun NavGraphBuilder.onboardingGraph(navController: NavController, onFinished: (playWrapped: Boolean) -> Unit) {
    fun goTo(route: Any) = navController.navigate(route) {
        popUpTo<OnboardingGraph> { inclusive = false }
        launchSingleTop = true
    }
    navigation<OnboardingGraph>(startDestination = WelcomeRoute) {
        composable<WelcomeRoute> {
            WelcomeScreen(onGranted = { goTo(ScanRoute) }, onDenied = { goTo(DeniedRoute) })
        }
        composable<DeniedRoute> {
            DeniedScreen(onGranted = { goTo(ScanRoute) })
        }
        composable<ScanRoute> {
            ScanScreen(
                onFoundMessages = { goTo(ReadyRoute) },
                onNoMessages = { goTo(NoMessagesRoute) },
                onNoPermission = { goTo(DeniedRoute) },
            )
        }
        composable<NoMessagesRoute> {
            NoMessagesScreen(onScanAgain = { goTo(ScanRoute) }, onFinished = { onFinished(false) })
        }
        composable<ReadyRoute> {
            ReadyScreen(onFinished = onFinished)
        }
    }
}
