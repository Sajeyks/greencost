package io.github.sajeyks.greencost.core.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/** Where a card can go. [packages] are tried in order; none installed means the system chooser. */
enum class Outlet(val label: String, val packages: List<String>) {
    WHATSAPP("WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b")),
    INSTAGRAM("Instagram", listOf("com.instagram.android")),
    X("X", listOf("com.twitter.android")),
    FACEBOOK("Facebook", listOf("com.facebook.katana", "com.facebook.lite")),
    SAVE("Save image", emptyList()),
    MORE("More", emptyList()),
}

sealed interface ShareResult {
    data object Opened : ShareResult
    /** The caption is on the clipboard because the app takes images only (Instagram, Facebook). */
    data object OpenedCaptionCopied : ShareResult
    data object Saved : ShareResult
    data class Failed(val message: String) : ShareResult
}

/** Writes card images and hands them to other apps. Every caption carries the download link. */
class ShareOutlets @Inject constructor(@ApplicationContext private val context: Context) {

    fun isInstalled(outlet: Outlet): Boolean = outlet.packages.any { installed(it) }

    suspend fun share(outlet: Outlet, image: Bitmap, fileName: String, caption: String, launch: (Intent) -> Unit): ShareResult {
        if (outlet == Outlet.SAVE) return save(image, fileName)
        val uri = writeToCache(image, fileName)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val target = outlet.packages.firstOrNull(::installed)
        // Instagram and Facebook drop the text, so the caption (with the link) goes to the clipboard.
        val dropsText = outlet == Outlet.INSTAGRAM || outlet == Outlet.FACEBOOK
        if (dropsText) copy(caption)
        return try {
            if (target != null) {
                launch(Intent(send).setPackage(target))
            } else {
                launch(Intent.createChooser(send, "Share your GreenCost card"))
            }
            if (dropsText) ShareResult.OpenedCaptionCopied else ShareResult.Opened
        } catch (e: ActivityNotFoundException) {
            ShareResult.Failed("No app could take the image.")
        }
    }

    private fun installed(pkg: String): Boolean =
        context.packageManager.getLaunchIntentForPackage(pkg) != null

    private fun copy(text: String) {
        context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("GreenCost", text))
    }

    private suspend fun writeToCache(image: Bitmap, fileName: String): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // only the latest card is kept
        val file = File(dir, "$fileName.png")
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    }

    /** Pictures/GreenCost. Android 10+ needs no permission; 8–9 asks for storage first (see the sheet). */
    private suspend fun save(image: Bitmap, fileName: String): ShareResult = withContext(Dispatchers.IO) {
        runCatching {
            val name = "$fileName-${System.currentTimeMillis() / 1000}.png"
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GreenCost")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("No gallery")
                resolver.openOutputStream(uri)?.use { image.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: error("No gallery")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "GreenCost").apply { mkdirs() }
                val file = File(dir, name)
                file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                android.media.MediaScannerConnection.scanFile(context, arrayOf(file.path), arrayOf("image/png"), null)
            }
            ShareResult.Saved
        }.getOrElse { ShareResult.Failed("Couldn't save the image.") }
    }
}
