package io.github.sajeyks.greencost.feature.settings.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.sajeyks.greencost.feature.settings.SettingsScreen
import kotlinx.serialization.Serializable

/** [addStatement] scrolls to PDF import and opens the file picker straight away. */
@Serializable data class SettingsRoute(val addStatement: Boolean = false)

/**
 * @param onDataDeleted everything was wiped: start again from onboarding.
 * @param onUpdateAvailable a manual check found a release: show the update sheet.
 * @param onHelpRead open the list of messages GreenCost couldn't read.
 */
fun NavGraphBuilder.settingsScreen(onDataDeleted: () -> Unit, onUpdateAvailable: () -> Unit, onHelpRead: () -> Unit) {
    composable<SettingsRoute> { SettingsScreen(onDataDeleted = onDataDeleted, onUpdateAvailable = onUpdateAvailable, onHelpRead = onHelpRead) }
}
