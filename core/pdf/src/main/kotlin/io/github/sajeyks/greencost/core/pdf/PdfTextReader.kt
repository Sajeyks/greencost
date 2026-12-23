package io.github.sajeyks.greencost.core.pdf

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PdfText {
    data class Read(val text: String, val fileName: String) : PdfText
    /** The file is locked and the password was missing or wrong. */
    data object NeedsPassword : PdfText
    data class Failed(val message: String) : PdfText
}

/** Opens a PDF the user picked and returns its text. The password is used once and never stored. */
@Singleton
class PdfTextReader @Inject constructor(@ApplicationContext private val context: Context) {
    private val ready by lazy { PDFBoxResourceLoader.init(context) }

    suspend fun read(uri: Uri, password: String?): PdfText = withContext(Dispatchers.IO) {
        ready
        val name = displayName(uri)
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext PdfText.Failed("Couldn't open the file.")
            stream.use { input ->
                PDDocument.load(input, password.orEmpty()).use { doc ->
                    val text = PDFTextStripper().apply { sortByPosition = true }.getText(doc)
                    PdfText.Read(text, name)
                }
            }
        } catch (_: InvalidPasswordException) {
            PdfText.NeedsPassword
        } catch (e: Exception) {
            PdfText.Failed(e.message ?: "Couldn't read the file.")
        }
    }

    private fun displayName(uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment ?: "statement.pdf"
}
