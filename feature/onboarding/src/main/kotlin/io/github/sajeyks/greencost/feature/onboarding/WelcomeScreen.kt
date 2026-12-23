package io.github.sajeyks.greencost.feature.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.component.LogoMark
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme

@Composable
internal fun WelcomeScreen(onGranted: () -> Unit, onDenied: () -> Unit) {
    val permission = rememberSmsPermission { granted -> if (granted) onGranted() else onDenied() }
    GcScreen(
        bottomBar = { GcPrimaryButton("Allow SMS access", onClick = permission::request) },
    ) {
        Spacer(Modifier.height(24.dp))
        LogoMark(size = 72.dp)
        Spacer(Modifier.height(8.dp))
        Text("How much has M-Pesa cost you?", style = GcTheme.type.display, color = GcTheme.colors.text)
        Text(
            "GreenCost reads your M-Pesa confirmation messages and adds up every fee, from the oldest message on your phone to today.",
            style = GcTheme.type.body,
            color = GcTheme.colors.text2,
        )
        Spacer(Modifier.height(8.dp))
        GcCard {
            Text("What Android will ask", style = GcTheme.type.heading, color = GcTheme.colors.text)
            Text(
                "Android words it as “send and view SMS messages”. GreenCost never sends SMS and only reads messages from MPESA. Everything stays on this phone, and the code is open on GitHub.",
                style = GcTheme.type.bodySmall,
                color = GcTheme.colors.text2,
            )
        }
    }
}
