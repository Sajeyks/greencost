package io.github.sajeyks.greencost.feature.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcChip
import io.github.sajeyks.greencost.core.designsystem.component.GcEyebrow
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme

@Composable
internal fun DeniedScreen(onGranted: () -> Unit) {
    val permission = rememberSmsPermission { granted -> if (granted) onGranted() }
    GcScreen {
        Spacer(Modifier.height(24.dp))
        GcEyebrow("Permission denied")
        Text("No problem. Here’s what you can do.", style = GcTheme.type.title, color = GcTheme.colors.text)
        Text(
            "Without SMS access GreenCost can’t see your M-Pesa messages. You still have ways in.",
            style = GcTheme.type.body,
            color = GcTheme.colors.text2,
        )
        Spacer(Modifier.height(4.dp))
        if (!permission.isBlocked) {
            Option("Ask me again", "Shows the Android prompt once more", onClick = permission::request)
        }
        Option(
            "Open app settings",
            if (permission.isBlocked) {
                "Android won’t ask again. Go to Permissions › SMS › Allow, then come back."
            } else {
                "If you chose “Don’t ask again”. Permissions › SMS › Allow"
            },
            onClick = permission::openAppSettings,
        )
        GcCard {
            Text("Use a PDF statement", style = GcTheme.type.heading, color = GcTheme.colors.text2)
            Text("No SMS access needed. No live tracking.", style = GcTheme.type.bodySmall, color = GcTheme.colors.text2)
            GcChip("Coming soon")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Why we ask: every fee is written inside the M-Pesa SMS itself. GreenCost reads those numbers on your phone and nothing leaves it.",
            style = GcTheme.type.caption,
            color = GcTheme.colors.text2,
        )
    }
}

@Composable
private fun Option(title: String, detail: String, onClick: () -> Unit) {
    GcCard(onClick = onClick) {
        Text(title, style = GcTheme.type.heading, color = GcTheme.colors.greenText)
        Text(detail, style = GcTheme.type.bodySmall, color = GcTheme.colors.text2)
    }
}
