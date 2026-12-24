package io.github.sajeyks.greencost.feature.settings

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.CsvExporter
import io.github.sajeyks.greencost.core.data.ScanManager
import io.github.sajeyks.greencost.core.data.ScanState
import io.github.sajeyks.greencost.core.data.StatementImporter
import io.github.sajeyks.greencost.core.data.StatementOutcome
import io.github.sajeyks.greencost.core.data.TransactionRepository
import io.github.sajeyks.greencost.core.data.UserDataRepository
import io.github.sajeyks.greencost.core.datastore.UserPreferences
import io.github.sajeyks.greencost.core.model.AppInfo
import io.github.sajeyks.greencost.core.model.Appearance
import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.StatementImport
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.core.updater.UpdateState
import io.github.sajeyks.greencost.core.updater.Updater
import io.github.sajeyks.greencost.feature.settings.navigation.SettingsRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** The PDF import, one step at a time. The password lives only in the screen, for one attempt. */
sealed interface PdfStep {
    data object Idle : PdfStep
    data class NeedsPassword(val uri: Uri, val fileName: String, val wrongPassword: Boolean) : PdfStep
    data class Working(val fileName: String) : PdfStep
    /** [known]: rows already counted from SMS or an earlier statement, matched rather than added. */
    data class Done(val fileName: String, val added: Int, val known: Int, val skipped: Int) : PdfStep
    data class Problem(val message: String) : PdfStep
}

data class SmsSource(val transactions: Int, val first: LocalDate?)

data class SettingsUiState(
    val prefs: UserPreferences = UserPreferences(),
    val sms: SmsSource = SmsSource(0, null),
    val imports: List<StatementImport> = emptyList(),
    val scanning: Boolean = false,
)

sealed interface SettingsEvent {
    data class Message(val text: String) : SettingsEvent
    data object DataDeleted : SettingsEvent
    data object UpdateAvailable : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val userData: UserDataRepository,
    private val transactions: TransactionRepository,
    private val scanManager: ScanManager,
    private val importer: StatementImporter,
    private val exporter: CsvExporter,
    private val updater: Updater,
    val appInfo: AppInfo,
) : ViewModel() {
    private val handle = savedStateHandle

    /** Open the picker once per visit: not again if this screen is restored later. */
    val openPickerOnStart: Boolean
        get() = handle.toRoute<SettingsRoute>().addStatement && handle.get<Boolean>(PICKER_OPENED) != true

    fun pickerOpened() {
        handle[PICKER_OPENED] = true
    }

    val state: StateFlow<SettingsUiState> = combine(
        userData.preferences,
        transactions.transactions,
        transactions.statementImports,
        scanManager.state,
    ) { prefs, all, imports, scan ->
        val fromSms = all.filter { DataSource.SMS in it.sources }
        SettingsUiState(
            prefs = prefs,
            sms = SmsSource(fromSms.size, fromSms.minOfOrNull { it.occurredAt.toLocalDate() }),
            imports = imports,
            scanning = scan is ScanState.Scanning,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val _pdf = MutableStateFlow<PdfStep>(PdfStep.Idle)
    val pdf: StateFlow<PdfStep> = _pdf.asStateFlow()

    val updateState: StateFlow<UpdateState> = updater.state
    val selfUpdates: Boolean get() = updater.enabled

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun setAppearance(value: Appearance) = viewModelScope.launch { userData.setAppearance(value) }
    fun setLiveTracking(on: Boolean) = viewModelScope.launch { userData.setLiveTracking(on) }
    fun setMonthlyRecap(on: Boolean) = viewModelScope.launch { userData.setMonthlyRecap(on) }

    fun rescan() {
        scanManager.start(fromScratch = true)
        viewModelScope.launch { _events.send(SettingsEvent.Message("Reading every M-Pesa message again. Nothing is counted twice.")) }
    }

    /** First try without a password: many statements need one, and the reader says so. */
    fun importStatement(uri: Uri, fileName: String, password: String?) = viewModelScope.launch {
        _pdf.value = PdfStep.Working(fileName)
        _pdf.value = when (val outcome = importer.import(uri, password?.takeIf { it.isNotEmpty() })) {
            is StatementOutcome.Imported -> {
                val r = outcome.result
                PdfStep.Done(outcome.fileName, r.added, (r.read - r.added).coerceAtLeast(0), r.notUnderstood)
            }
            StatementOutcome.NeedsPassword -> PdfStep.NeedsPassword(uri, fileName, wrongPassword = password != null)
            StatementOutcome.NotAStatement -> PdfStep.Problem("That PDF doesn’t look like an M-Pesa statement.")
            is StatementOutcome.Failed -> PdfStep.Problem(outcome.message)
        }
    }

    fun cancelPdf() {
        _pdf.value = PdfStep.Idle
    }

    fun exportCsv(uri: Uri) = viewModelScope.launch {
        val message = runCatching { exporter.export(uri) }
            .fold({ "Exported ${Format.count(it)} transactions." }, { "Couldn’t write the file." })
        _events.send(SettingsEvent.Message(message))
    }

    fun deleteAll() = viewModelScope.launch {
        transactions.deleteAll()
        userData.reset()
        scanManager.clear()
        _events.send(SettingsEvent.DataDeleted)
    }

    fun checkForUpdates() = viewModelScope.launch {
        when (val s = updater.check()) {
            is UpdateState.Available -> _events.send(SettingsEvent.UpdateAvailable)
            UpdateState.UpToDate -> _events.send(SettingsEvent.Message("You have the latest version, ${appInfo.versionName}."))
            is UpdateState.Failed -> _events.send(SettingsEvent.Message(s.message))
            else -> Unit
        }
    }
}

private const val PICKER_OPENED = "picker_opened"
