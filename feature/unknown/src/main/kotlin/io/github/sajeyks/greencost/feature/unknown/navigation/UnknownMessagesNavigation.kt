package io.github.sajeyks.greencost.feature.unknown.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.sajeyks.greencost.feature.unknown.UnknownMessagesScreen
import kotlinx.serialization.Serializable

@Serializable data object UnknownMessagesRoute

fun NavController.navigateToUnknownMessages() = navigate(UnknownMessagesRoute) { launchSingleTop = true }

fun NavGraphBuilder.unknownMessagesScreen(onBack: () -> Unit) {
    composable<UnknownMessagesRoute> { UnknownMessagesScreen(onBack = onBack) }
}
