package io.github.sajeyks.greencost.feature.update

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcProgressBar
import io.github.sajeyks.greencost.core.designsystem.component.GcSecondaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcTextButton
import io.github.sajeyks.greencost.core.designsystem.component.LogoMark
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.updater.AvailableUpdate
import io.github.sajeyks.greencost.core.updater.UpdateState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Sits over the whole app. Opens by itself for a new release the user hasn't put off, or when
 * [requested] (Settings → Check for updates, or the update notification).
 */
@Composable
fun UpdateSheetHost(requested: Boolean, onClosed: () -> Unit, viewModel: UpdateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(requested) { if (requested) viewModel.onOpenRequested() }
    val busy = state.update is UpdateState.Downloading || state.update is UpdateState.Installing
    val visible = requested || state.offerOnItsOwn || busy
    if (!visible) return
    UpdateSheet(
        state = state,
        releasesPage = viewModel.releasesPage,
        onInstall = viewModel::install,
        onLater = { update ->
            viewModel.later(update)
            onClosed()
        },
        allowInstallsIntent = viewModel::allowInstallsIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateSheet(
    state: UpdateUiState,
    releasesPage: String,
    onInstall: (AvailableUpdate) -> Unit,
    onLater: (AvailableUpdate?) -> Unit,
    allowInstallsIntent: () -> Intent,
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    val s = state.update
    val update = when (s) {
        is UpdateState.Available -> s.update
        is UpdateState.Downloading -> s.update
        is UpdateState.Installing -> s.update
        is UpdateState.NeedsInstallPermission -> s.update
        is UpdateState.Failed -> s.update
        else -> null
    }
    // Back from "Install unknown apps": carry on if it's now allowed.
    LifecycleResumeEffect(s) {
        if (s is UpdateState.NeedsInstallPermission && context.packageManager.canRequestPackageInstalls()) onInstall(s.update)
        onPauseOrDispose { }
    }

    ModalBottomSheet(
        onDismissRequest = { if (s !is UpdateState.Downloading && s !is UpdateState.Installing) onLater(update) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = GcDimens.screenPadding).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LogoMark(size = 48.dp)
                Column {
                    Text(title(s), style = GcTheme.type.title.copy(fontSize = GcTheme.type.heading.fontSize * 1.3f), color = c.text, modifier = Modifier.semantics { heading() })
                    if (update != null) {
                        Text("v${state.installedVersion} → v${update.versionName} · ${size(update.apkSize)}", style = GcTheme.type.numberSmall, color = c.text2)
                    }
                }
            }

            if (update != null && update.notes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    update.notes.take(5).forEach { note ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("+", style = GcTheme.type.heading, color = c.greenText)
                            Text(note, style = GcTheme.type.bodySmall, color = c.text)
                        }
                    }
                }
            }
            if (update != null) {
                GcTextButton("Full release notes on GitHub", onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, update.pageUrl.ifBlank { releasesPage }.toUri())) })
            }

            when (s) {
                is UpdateState.Downloading -> {
                    GcProgressBar(s.fraction)
                    Text("Downloading… ${(s.fraction * 100).roundToInt()}%", style = GcTheme.type.caption, color = c.text2)
                }
                is UpdateState.Installing -> Text("Installing. Android will ask you to confirm.", style = GcTheme.type.bodySmall, color = c.text2)
                is UpdateState.NeedsInstallPermission -> Text(
                    "Android needs your OK for GreenCost to install its own updates. Turn on “Allow from this source”, then come back.",
                    style = GcTheme.type.bodySmall,
                    color = c.text,
                )
                is UpdateState.Failed -> Text(s.message, style = GcTheme.type.bodySmall, color = c.feeText)
                UpdateState.UpToDate -> Text("You have the latest version.", style = GcTheme.type.bodySmall, color = c.text2)
                UpdateState.Checking, UpdateState.Idle -> Text("Looking for a new release on GitHub…", style = GcTheme.type.bodySmall, color = c.text2)
                is UpdateState.Available -> Unit
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surface2).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(GcIcons.Shield, contentDescription = null, tint = c.greenText, modifier = Modifier.size(20.dp))
                Text("From the official GitHub release. Checksum and signature are checked before installing.", style = GcTheme.type.caption, color = c.text2)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val busy = s is UpdateState.Downloading || s is UpdateState.Installing
                if (!busy) GcSecondaryButton(if (update == null) "Close" else "Later", onClick = { onLater(update) }, modifier = Modifier.weight(1f))
                when (s) {
                    is UpdateState.Available -> GcPrimaryButton("Update", onClick = { onInstall(s.update) }, modifier = Modifier.weight(1f))
                    is UpdateState.NeedsInstallPermission -> GcPrimaryButton("Allow", onClick = { context.startActivity(allowInstallsIntent()) }, modifier = Modifier.weight(1f))
                    is UpdateState.Failed -> if (s.update != null) GcPrimaryButton("Try again", onClick = { onInstall(s.update!!) }, modifier = Modifier.weight(1f))
                    else -> if (busy) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun title(s: UpdateState) = when (s) {
    is UpdateState.Available, is UpdateState.NeedsInstallPermission -> "Update ready"
    is UpdateState.Downloading -> "Downloading update"
    is UpdateState.Installing -> "Installing update"
    is UpdateState.Failed -> "Update didn’t finish"
    UpdateState.UpToDate -> "You’re up to date"
    UpdateState.Checking, UpdateState.Idle -> "Checking for updates"
}

private fun size(bytes: Long): String =
    if (bytes <= 0) "size unknown" else String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
