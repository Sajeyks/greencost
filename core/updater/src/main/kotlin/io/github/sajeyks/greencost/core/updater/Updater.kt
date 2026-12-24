package io.github.sajeyks.greencost.core.updater

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sajeyks.greencost.core.datastore.PreferencesDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val update: AvailableUpdate) : UpdateState
    data class Downloading(val update: AvailableUpdate, val fraction: Float) : UpdateState
    data class Installing(val update: AvailableUpdate) : UpdateState
    /** Android needs "Install unknown apps" allowed for GreenCost first. */
    data class NeedsInstallPermission(val update: AvailableUpdate) : UpdateState
    data class Failed(val message: String, val update: AvailableUpdate?) : UpdateState
}

/**
 * Self-update from GitHub Releases (plan §7): check → download → verify checksum and signing
 * key → install with PackageInstaller. Android also refuses an APK signed by a different key.
 */
@Singleton
class Updater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: UpdateConfig,
    private val preferences: PreferencesDataSource,
) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    val enabled: Boolean get() = config.enabled
    val installedVersionName: String get() = config.installedVersionName
    val releasesPage: String get() = config.releasesPage

    /** Looks for a newer release. Network errors are quiet: the next check will try again. */
    suspend fun check(): UpdateState {
        if (!config.enabled) return UpdateState.UpToDate.also { _state.value = it }
        if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Installing) return _state.value
        _state.value = UpdateState.Checking
        val result = runCatching {
            withContext(Dispatchers.IO) {
                // 404: the repository has no releases yet, which is "up to date", not an error.
                val body = get(config.latestManifest) ?: return@withContext null
                pickUpdate(updateJson.decodeFromString(UpdateManifest.serializer(), body), config, Build.VERSION.SDK_INT)
            }
        }
        preferences.setLastUpdateCheckMillis(System.currentTimeMillis())
        _state.value = result.fold(
            onSuccess = { it?.let(UpdateState::Available) ?: UpdateState.UpToDate },
            onFailure = { UpdateState.Failed(checkFailure(it), null) },
        )
        return _state.value
    }

    /** Downloads, verifies and hands the APK to the system installer. */
    suspend fun downloadAndInstall(update: AvailableUpdate) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsInstallPermission(update)
            return
        }
        val apk = File(context.cacheDir, "updates/greencost-${update.versionCode}.apk")
        try {
            download(update, apk)
            check(sha256(apk) == update.sha256) { "The download didn't match the published checksum." }
            check(sameSigner(apk)) { "The download isn't signed by the GreenCost key." }
            _state.value = UpdateState.Installing(update)
            install(apk)
        } catch (e: Exception) {
            apk.delete()
            _state.value = UpdateState.Failed(e.message ?: "The update failed.", update)
        }
    }

    /** Intent to the system page where the user allows installs from GreenCost. */
    fun installPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    suspend fun dismiss(update: AvailableUpdate) {
        preferences.setDismissedUpdateVersionCode(update.versionCode)
        _state.value = UpdateState.Idle
    }

    internal fun onInstallResult(status: Int, message: String?) {
        val update = (state.value as? UpdateState.Installing)?.update
        if (status != PackageInstaller.STATUS_SUCCESS) {
            _state.value = UpdateState.Failed(message ?: "Android didn't install the update.", update)
        }
    }

    private suspend fun download(update: AvailableUpdate, into: File) = withContext(Dispatchers.IO) {
        into.parentFile?.mkdirs()
        val connection = open(update.apkUrl)
        val total = connection.contentLengthLong.takeIf { it > 0 } ?: update.apkSize
        connection.inputStream.use { input ->
            into.outputStream().use { out ->
                val buffer = ByteArray(64 * 1024)
                var read = 0L
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    read += n
                    if (total > 0) _state.value = UpdateState.Downloading(update, (read.toFloat() / total).coerceIn(0f, 1f))
                }
            }
        }
    }

    private fun sameSigner(apk: File): Boolean {
        val pm = context.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val archive = pm.getPackageArchiveInfo(apk.path, flags)?.signingInfo ?: return false
        val installed = pm.getPackageInfo(context.packageName, flags).signingInfo ?: return false
        fun certs(info: android.content.pm.SigningInfo) =
            (if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory)
                .orEmpty().map { sha256(it.toByteArray()) }.toSet()
        return certs(archive).intersect(certs(installed)).isNotEmpty()
    }

    private fun install(apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("greencost.apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val callback = PendingIntent.getBroadcast(
                context,
                id,
                Intent(context, InstallResultReceiver::class.java),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            session.commit(callback.intentSender)
        }
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "GreenCost-Android")
    }

    /** The body, or null for 404. Other failures throw. */
    private fun get(url: String): String? = open(url).let { c ->
        if (c.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
        if (c.responseCode !in 200..299) throw HttpStatusException(c.responseCode)
        c.inputStream.bufferedReader().use { it.readText() }
    }

    private class HttpStatusException(val code: Int) : Exception("HTTP $code")

    private companion object {
        /** Says what actually went wrong, so "no connection" is only shown when that's true. */
        fun checkFailure(e: Throwable): String = when {
            e is HttpStatusException && (e.code == 403 || e.code == 429) -> "GitHub is busy right now. Try again in a little while."
            e is HttpStatusException && e.code >= 500 -> "GitHub is having trouble right now. Try again later."
            e is java.io.IOException -> "Couldn't reach GitHub. Check your connection and try again."
            else -> "Couldn't read the latest release. Try again later, or update from the website."
        }

        fun sha256(file: File): String = file.inputStream().use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }

        fun sha256(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
