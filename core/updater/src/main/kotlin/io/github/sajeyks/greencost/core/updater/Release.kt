package io.github.sajeyks.greencost.core.updater

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The parts of GitHub's release JSON we use. */
@Serializable
internal data class GitHubRelease(
    @SerialName("tag_name") val tag: String,
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val pageUrl: String,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<Asset> = emptyList(),
) {
    @Serializable
    data class Asset(
        val name: String,
        @SerialName("browser_download_url") val url: String,
        val size: Long = 0,
    )
}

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
)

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

/** Release notes → short bullet lines ("- Reads Pochi fees" → "Reads Pochi fees"). */
internal fun bulletsOf(body: String?): List<String> =
    body.orEmpty().lines()
        .map { it.trim() }
        .filter { it.startsWith("- ") || it.startsWith("* ") || it.startsWith("+ ") }
        .map { it.drop(2).trim().replace(Regex("""\*\*|__|`"""), "") }
        .filter { it.isNotEmpty() }
        .take(6)

/** Picks the update from a release, or null when it is not newer or not usable here. */
internal fun pickUpdate(release: GitHubRelease, manifest: UpdateManifest, installedCode: Int, sdk: Int): AvailableUpdate? {
    if (release.draft || release.prerelease) return null
    if (manifest.versionCode <= installedCode || sdk < manifest.minSdk) return null
    if (!manifest.sha256.matches(Regex("[0-9a-f]{64}"))) return null
    val apk = release.assets.firstOrNull { it.name == manifest.apk } ?: return null
    return AvailableUpdate(
        versionCode = manifest.versionCode,
        versionName = manifest.versionName,
        apkUrl = apk.url,
        apkSize = apk.size,
        sha256 = manifest.sha256,
        notes = bulletsOf(release.body),
        pageUrl = release.pageUrl,
    )
}
