package io.github.sajeyks.greencost.feature.transactions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcChip
import io.github.sajeyks.greencost.core.designsystem.component.GcIconButton
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcSegmented
import io.github.sajeyks.greencost.core.designsystem.component.GcTextButton
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.core.ui.TransactionRow
import io.github.sajeyks.greencost.core.ui.TransactionText
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
private val dateTime = DateTimeFormatter.ofPattern("EEE d MMM yyyy, h:mm a", Locale.US)

@Composable
internal fun TransactionsScreen(onBack: () -> Unit, viewModel: TransactionsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf<Transaction?>(null) }
    val c = GcTheme.colors
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(c.background).safeDrawingPadding()) {
        Column(Modifier.padding(horizontal = GcDimens.screenPadding).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GcIconButton(GcIcons.Back, "Back", onClick = onBack)
                Text(
                    state.month?.format(monthTitle) ?: "All transactions",
                    style = GcTheme.type.title,
                    color = c.text,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }
            if (state.month != null) GcTextButton("Show every month", onClick = viewModel::clearMonth)
            GcSegmented(TxFilter.entries, state.filter, { it.label }, viewModel::setFilter)
        }
        if (!state.loading && state.groups.isEmpty()) {
            Text("Nothing here.", style = GcTheme.type.body, color = c.text2, modifier = Modifier.padding(GcDimens.screenPadding))
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = GcDimens.screenPadding, vertical = 12.dp),
        ) {
            state.groups.forEach { group ->
                item(key = "h-${group.month}") {
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(group.month.format(monthTitle), style = GcTheme.type.label, color = c.text2, modifier = Modifier.weight(1f).semantics { heading() })
                        Text("${Format.ksh(group.fees)} fees", style = GcTheme.type.numberSmall, color = c.feeText)
                    }
                }
                items(group.items, key = { it.key }) { t -> TransactionRow(t, withYear = false, onClick = { open = t }) }
            }
        }
    }
    open?.let { Detail(it, onDismiss = { open = null }) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Detail(t: Transaction, onDismiss: () -> Unit) {
    val c = GcTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = GcDimens.screenPadding).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(TransactionText.title(t), style = GcTheme.type.title, color = c.text)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (DataSource.SMS in t.sources) GcChip("From SMS")
                if (DataSource.PDF in t.sources) GcChip("From PDF statement")
                if (t.feeEstimated) GcChip("Fee estimated", container = c.feeTint, content = c.onFeeTint)
            }
            Field("Type", TransactionText.kind(t.kind))
            Field("Amount", Format.ksh(t.amount, showCents = true))
            Field("Fee", t.fee?.let { (if (t.feeEstimated) "~" else "") + Format.ksh(it, showCents = true) } ?: "Not stated in the message")
            if (t.feeEstimated) Text(TransactionText.ESTIMATE_NOTE, style = GcTheme.type.caption, color = c.text2)
            t.fuliza?.accessFee?.let { Field("Fuliza access fee", Format.ksh(it, showCents = true)) }
            Field("When", t.occurredAt.format(dateTime))
            t.receiptCode?.let { Field("M-Pesa code", it) }
            t.balanceAfter?.let { Field("Balance after", Format.ksh(it, showCents = true)) }
            t.rawText?.let {
                Text("Original message", style = GcTheme.type.label, color = c.text2, modifier = Modifier.padding(top = 6.dp))
                Text(
                    it,
                    style = GcTheme.type.numberSmall,
                    color = c.text,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surface2).padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(label, style = GcTheme.type.bodySmall, color = GcTheme.colors.text2, modifier = Modifier.weight(1f))
        Text(value, style = GcTheme.type.bodySmall, color = GcTheme.colors.text)
    }
}
