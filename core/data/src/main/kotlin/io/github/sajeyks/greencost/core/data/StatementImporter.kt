package io.github.sajeyks.greencost.core.data

import android.net.Uri
import io.github.sajeyks.greencost.core.model.ImportResult
import io.github.sajeyks.greencost.core.parser.MpesaStatementParser
import io.github.sajeyks.greencost.core.pdf.PdfText
import io.github.sajeyks.greencost.core.pdf.PdfTextReader
import javax.inject.Inject
import javax.inject.Singleton

sealed interface StatementOutcome {
    data class Imported(val fileName: String, val result: ImportResult) : StatementOutcome
    data object NeedsPassword : StatementOutcome
    data object NotAStatement : StatementOutcome
    data class Failed(val message: String) : StatementOutcome
}

/** PDF statement → transactions → the same merge rule as SMS, so nothing is counted twice. */
@Singleton
class StatementImporter @Inject constructor(
    private val reader: PdfTextReader,
    private val repository: TransactionRepository,
) {
    private val parser = MpesaStatementParser()

    suspend fun import(uri: Uri, password: String?): StatementOutcome =
        when (val text = reader.read(uri, password)) {
            PdfText.NeedsPassword -> StatementOutcome.NeedsPassword
            is PdfText.Failed -> StatementOutcome.Failed(text.message)
            is PdfText.Read -> {
                val parsed = parser.parse(text.text)
                if (parsed.looksEmpty || parsed.transactions.isEmpty()) {
                    StatementOutcome.NotAStatement
                } else {
                    StatementOutcome.Imported(text.fileName, repository.importStatement(text.fileName, parsed.transactions, parsed.notUnderstood))
                }
            }
        }
}
