package io.github.sajeyks.greencost.feature.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.data.ScanState
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcEyebrow
import io.github.sajeyks.greencost.core.designsystem.component.GcNumberedRow
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.component.GcTextButton
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.ui.Format

@Composable
internal fun NoMessagesScreen(
    onScanAgain: () -> Unit,
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.scanState.collectAsStateWithLifecycle()
    val all = (state as? ScanState.Done)?.allMessages
    GcScreen(
        bottomBar = {
            GcPrimaryButton("Scan again", onClick = onScanAgain)
            GcTextButton("Continue to the app", onClick = { viewModel.finish(onFinished) }, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
        },
    ) {
        Spacer(Modifier.height(24.dp))
        GcEyebrow("No M-Pesa messages found")
        Text("We didn’t find any M-Pesa messages", style = GcTheme.type.title, color = GcTheme.colors.text)
        Text(
            if (all != null) "We looked through ${Format.count(all)} messages on this phone. None came from MPESA." else "None of the messages on this phone came from MPESA.",
            style = GcTheme.type.body,
            color = GcTheme.colors.text2,
        )
        GcCard {
            Text("This usually means", style = GcTheme.type.heading, color = GcTheme.colors.text)
            GcNumberedRow(1, "This is a new phone, or your messages were cleared.")
            GcNumberedRow(2, "Your M-Pesa line is on another SIM or phone.")
            GcNumberedRow(3, "Another SMS app is hiding them. Check your default SMS app’s spam or archive.")
        }
        Text(
            "New M-Pesa messages will show up each time you open GreenCost. You can also add an M-Pesa PDF statement in Settings.",
            style = GcTheme.type.caption,
            color = GcTheme.colors.text2,
        )
    }
}
