package io.github.sajeyks.greencost.core.updater

/** Provided by the app: where releases live and what is installed now. */
data class UpdateConfig(
    /** False in builds distributed by a store, which updates them itself. */
    val enabled: Boolean,
    val owner: String,
    val repo: String,
    val installedVersionCode: Int,
    val installedVersionName: String,
) {
    val latestReleaseApi: String get() = "https://api.github.com/repos/$owner/$repo/releases/latest"
    val releasesPage: String get() = "https://github.com/$owner/$repo/releases"
}
