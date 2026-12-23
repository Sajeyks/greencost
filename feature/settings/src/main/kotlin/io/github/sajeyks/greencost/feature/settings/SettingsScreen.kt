package io.github.sajeyks.greencost.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcChip
import io.github.sajeyks.greencost.core.designsystem.component.GcEyebrow
import io.github.sajeyks.greencost.core.designsystem.component.GcHeader
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcLinkRow
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.component.GcSecondaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcSegmented
import io.github.sajeyks.greencost.core.designsystem.component.GcSwitchRow
import io.github.sajeyks.greencost.core.designsystem.component.GcTextButton
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.model.Appearance
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.core.updater.UpdateState
import java.time.LocalDate

@Composable
internal fun SettingsScreen(onDataDeleted: () -> Unit, onUpdateAvailable: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pdf by viewModel.pdf.collectAsStateWithLifecycle()
    val update by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showLicences by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { e ->
            when (e) {
                is SettingsEvent.Message -> message = e.text
                SettingsEvent.DataDeleted -> onDataDeleted()
                SettingsEvent.UpdateAvailable -> onUpdateAvailable()
            }
        }
    }

    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importStatement(uri, displayName(context, uri), password = null)
    }
    val createCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.exportCsv(uri)
    }
    LaunchedEffect(Unit) {
        if (viewModel.openPickerOnStart) pickPdf.launch(arrayOf("application/pdf"))
    }

    LaunchedEffect(message) {
        if (message != null) {
            delay(4_000)
            message = null
        }
    }

    // Results show pinned at the bottom, next to where the user tapped.
    GcScreen(
        bottomBar = message?.let { text ->
            {
                Text(
                    text,
                    style = GcTheme.type.bodySmall,
                    color = GcTheme.colors.greenText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GcTheme.colors.tint)
                        .padding(12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        },
    ) {
        GcHeader("Settings")

        Section("Appearance")
        GcSegmented(Appearance.entries, state.prefs.appearance, { it.label() }, viewModel::setAppearance)

        Section("Tracking")
        GcCard {
            GcSwitchRow(
                "Keep tracking new fees",
                state.prefs.liveTracking,
                viewModel::setLiveTracking,
                supporting = "Adds each new M-Pesa message as it arrives",
            )
            GcSwitchRow(
                "Monthly fee recap",
                state.prefs.monthlyRecap,
                viewModel::setMonthlyRecap,
                supporting = "A notification on the 1st with last month’s total",
            )
        }

        Section("Data sources")
        SmsCard(state)
        PdfCard(pdf, state, onPick = { pickPdf.launch(arrayOf("application/pdf")) }, viewModel = viewModel)

        Section("Your data")
        GcCard {
            GcLinkRow(
                if (state.scanning) "Reading messages…" else "Rescan all messages",
                onClick = viewModel::rescan,
                supporting = "Reads your inbox from the start. Nothing is counted twice.",
            )
            GcLinkRow(
                "Export fees as CSV",
                onClick = { createCsv.launch("greencost-fees-${LocalDate.now()}.csv") },
                supporting = "Every transaction, for any spreadsheet",
            )
            GcLinkRow(
                "Delete all GreenCost data",
                onClick = { confirmDelete = true },
                supporting = "Removes everything GreenCost stored. Your SMS stay untouched.",
                titleColor = GcTheme.colors.feeText,
            )
        }

        Section("About")
        GcCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("GreenCost ${viewModel.appInfo.versionName}", style = GcTheme.type.heading, color = GcTheme.colors.text, modifier = Modifier.weight(1f))
                if (update is UpdateState.Available) GcChip("Update ready")
            }
            Text(
                if (viewModel.appInfo.selfUpdates) {
                    "Everything stays on this phone. GreenCost only goes online to look for its own updates."
                } else {
                    "Everything stays on this phone. GreenCost never goes online."
                },
                style = GcTheme.type.caption,
                color = GcTheme.colors.text2,
            )
            if (viewModel.selfUpdates) {
                GcLinkRow(
                    if (update is UpdateState.Checking) "Checking…" else "Check for updates",
                    onClick = viewModel::checkForUpdates,
                )
            }
            GcLinkRow("Privacy policy", onClick = { context.open(viewModel.appInfo.privacyPage) })
            GcLinkRow("Source code on GitHub", onClick = { context.open(viewModel.appInfo.sourcePage) })
            GcLinkRow("Get the app link", onClick = { context.open(viewModel.appInfo.downloadPage) }, supporting = viewModel.appInfo.shortLink)
            GcLinkRow("Open-source licences", onClick = { showLicences = true })
        }

        if (viewModel.appInfo.socials.isNotEmpty()) {
            Section("Follow the developer")
            GcCard {
                viewModel.appInfo.socials.forEach { social ->
                    GcLinkRow(social.network, onClick = { context.open(social.url) }, supporting = social.handle)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete all GreenCost data?") },
            text = {
                Text(
                    "Your fees, imports and settings are removed, and GreenCost starts over from your SMS. " +
                        "Your messages themselves are not touched. To stop GreenCost reading them, remove its SMS permission in Android settings.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteAll()
                }) { Text("Delete", color = GcTheme.colors.feeText) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep", color = GcTheme.colors.greenText) } },
            containerColor = GcTheme.colors.surface,
            titleContentColor = GcTheme.colors.text,
            textContentColor = GcTheme.colors.text2,
        )
    }
    if (showLicences) Licences(onDismiss = { showLicences = false })
}

@Composable
private fun Section(title: String) {
    GcEyebrow(title, Modifier.padding(top = 8.dp))
}

private fun Appearance.label() = when (this) {
    Appearance.SYSTEM -> "System"
    Appearance.LIGHT -> "Light"
    Appearance.DARK -> "Dark"
}

@Composable
private fun SmsCard(state: SettingsUiState) {
    val c = GcTheme.colors
    GcCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(GcIcons.Message, contentDescription = null, tint = c.greenText)
            Column(Modifier.weight(1f)) {
                Text("SMS inbox", style = GcTheme.type.heading, color = c.text)
                Text(
                    "${Format.count(state.sms.transactions)} transactions" + (state.sms.first?.let { " · ${Format.monthYear(it)} to today" } ?: ""),
                    style = GcTheme.type.caption,
                    color = c.text2,
                )
            }
            if (state.prefs.liveTracking) GcChip("Live")
        }
    }
}

@Composable
private fun PdfCard(step: PdfStep, state: SettingsUiState, onPick: () -> Unit, viewModel: SettingsViewModel) {
    val c = GcTheme.colors
    GcCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(GcIcons.File, contentDescription = null, tint = c.greenText)
            Column(Modifier.weight(1f)) {
                Text("M-Pesa PDF statements", style = GcTheme.type.heading, color = c.text)
                Text("Reach years your SMS no longer has. Nothing is counted twice.", style = GcTheme.type.caption, color = c.text2)
            }
        }
        when (step) {
            PdfStep.Idle -> GcSecondaryButton("Add a statement", onClick = onPick)
            is PdfStep.Working -> Text("Reading ${step.fileName}…", style = GcTheme.type.bodySmall, color = c.text2)
            is PdfStep.NeedsPassword -> PasswordStep(step, viewModel)
            is PdfStep.Done -> {
                Text(step.message, style = GcTheme.type.bodySmall, color = c.greenText)
                GcSecondaryButton("Add another", onClick = onPick)
            }
            is PdfStep.Problem -> {
                Text(step.message, style = GcTheme.type.bodySmall, color = c.feeText)
                GcSecondaryButton("Choose a different file", onClick = onPick)
            }
        }
        state.imports.forEach { imp ->
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(imp.fileName, style = GcTheme.type.bodySmall, color = c.text, maxLines = 1)
                    val range = if (imp.firstDate != null && imp.lastDate != null) "${Format.monthYear(imp.firstDate!!)} – ${Format.monthYear(imp.lastDate!!)} · " else ""
                    Text("$range${Format.count(imp.result.added)} added", style = GcTheme.type.caption, color = c.text2)
                }
            }
        }
    }
}

@Composable
private fun PasswordStep(step: PdfStep.NeedsPassword, viewModel: SettingsViewModel) {
    val c = GcTheme.colors
    // Held only here, for one attempt; never saved.
    var password by remember(step) { mutableStateOf("") }
    fun submit() {
        val p = password
        password = ""
        viewModel.importStatement(step.uri, step.fileName, p)
    }
    Text(step.fileName, style = GcTheme.type.bodySmall, color = c.text)
    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Statement password") },
        singleLine = true,
        isError = step.wrongPassword,
        supportingText = {
            Text(if (step.wrongPassword) "That password didn’t open it. Try again." else "Usually the code sent with your statement. Used once to open the file, never stored.")
        },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (password.isNotEmpty()) submit() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.green,
            focusedLabelColor = c.greenText,
            cursorColor = c.greenText,
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
    GcPrimaryButton("Unlock", onClick = ::submit, enabled = password.isNotEmpty())
    GcTextButton("Cancel", onClick = viewModel::cancelPdf, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun Licences(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open-source licences") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(GcDimens.gap)) {
                listOf(
                    "GreenCost" to "MIT License",
                    "Space Grotesk, Inter, JetBrains Mono" to "SIL Open Font License 1.1",
                    "PdfBox-Android" to "Apache License 2.0",
                    "ZXing" to "Apache License 2.0",
                    "AndroidX, Jetpack Compose, Kotlin, Dagger Hilt" to "Apache License 2.0",
                ).forEach { (name, licence) ->
                    Column {
                        Text(name, style = GcTheme.type.heading, color = GcTheme.colors.text)
                        Text(licence, style = GcTheme.type.caption, color = GcTheme.colors.text2)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = GcTheme.colors.greenText) } },
        containerColor = GcTheme.colors.surface,
    )
}

private fun displayName(context: Context, uri: Uri): String =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: "statement.pdf"

private fun Context.open(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
}
