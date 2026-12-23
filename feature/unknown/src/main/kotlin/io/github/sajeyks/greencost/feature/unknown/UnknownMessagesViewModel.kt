package io.github.sajeyks.greencost.feature.unknown

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.FormatReport
import io.github.sajeyks.greencost.core.data.TransactionRepository
import io.github.sajeyks.greencost.core.model.AppInfo
import io.github.sajeyks.greencost.core.model.MessageLabel
import io.github.sajeyks.greencost.core.model.UnknownMessage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

/** One message as the screen shows it: only ever the redacted text. */
data class UnknownItem(
    val smsId: Long,
    val receivedAt: Instant,
    val redacted: String,
    val status: UnknownMessage.Status,
    val label: MessageLabel?,
)

data class UnknownUiState(val loading: Boolean = true, val items: List<UnknownItem> = emptyList()) {
    val waiting: Int get() = items.count { it.status == UnknownMessage.Status.NEW }
}

@HiltViewModel
class UnknownMessagesViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val appInfo: AppInfo,
) : ViewModel() {
    val state: StateFlow<UnknownUiState> = repository.unknownMessages.map { list ->
        UnknownUiState(
            loading = false,
            items = list
                .sortedWith(compareBy<UnknownMessage> { it.status != UnknownMessage.Status.NEW }.thenByDescending { it.receivedAt })
                .map { UnknownItem(it.smsId, it.receivedAt, FormatReport.redact(it.body), it.status, it.label) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UnknownUiState())

    /** "Not a transaction": hide it here and stop counting it as not understood. */
    fun dismiss(item: UnknownItem) = viewModelScope.launch {
        repository.markUnknown(item.smsId, UnknownMessage.Status.DISMISSED, MessageLabel.NOT_A_TRANSACTION)
    }

    fun issueUrl(label: MessageLabel, text: String) =
        FormatReport.issueUrl(appInfo.sourcePage, label, text, appInfo.versionName)

    fun shareText(label: MessageLabel, text: String) = FormatReport.text(label, text, appInfo.versionName)

    fun markSent(item: UnknownItem, label: MessageLabel) = viewModelScope.launch {
        repository.markUnknown(item.smsId, UnknownMessage.Status.REPORTED, label)
    }
}
