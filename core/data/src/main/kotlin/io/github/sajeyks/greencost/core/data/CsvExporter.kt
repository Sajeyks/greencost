package io.github.sajeyks.greencost.core.data

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Writes every transaction as CSV to a file the user picked. Returns how many rows were written. */
class CsvExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: TransactionRepository,
) {
    suspend fun export(uri: Uri): Int = withContext(Dispatchers.IO) {
        val all = repository.transactions.first()
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Couldn't open the file.")
        stream.bufferedWriter().use { TransactionCsv.write(all, it) }
        all.size
    }
}
