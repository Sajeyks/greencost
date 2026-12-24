package io.github.sajeyks.greencost.core.updater

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** `update.json`, attached to every release by the release workflow. */
@Serializable
internal data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    /** File name of the APK asset. */
    val apk: String,
    /** Lower-case hex SHA-256 of the APK. */
    val sha256: String,
    val minSdk: Int = 26,
    /** Release tag, e.g. "v0.1.4". Older manifests leave it out: then it's "v" + versionName. */
    val tag: String? = null,
    /** The release notes' bullet lines, shown in the update sheet. */
    val notes: List<String> = emptyList(),
    val apkSize: Long = 0,
) {
    val releaseTag: String get() = tag ?: "v$versionName"
}

/** An update the user can install. */
data class AvailableUpdate(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val apkSize: Long,
    val sha256: String,
    val notes: List<String>,
    val pageUrl: String,
)

internal val updateJson = Json { ignoreUnknownKeys = true }

/** The update a manifest describes, or null when it is not newer or not usable here. */
internal fun pickUpdate(manifest: UpdateManifest, config: UpdateConfig, sdk: Int): AvailableUpdate? {
    if (manifest.versionCode <= config.installedVersionCode || sdk < manifest.minSdk) return null
    if (!manifest.sha256.matches(Regex("[0-9a-f]{64}"))) return null
    if (!manifest.apk.matches(Regex("""[\w.-]+\.apk"""))) return null
    return AvailableUpdate(
        versionCode = manifest.versionCode,
        versionName = manifest.versionName,
        apkUrl = config.assetUrl(manifest.releaseTag, manifest.apk),
        apkSize = manifest.apkSize,
        sha256 = manifest.sha256,
        notes = manifest.notes.map { it.trim() }.filter { it.isNotEmpty() }.take(6),
        pageUrl = config.releasePage(manifest.releaseTag),
    )
}
