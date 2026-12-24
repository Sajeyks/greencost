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
    /**
     * The newest release's update.json, from GitHub's download servers. Deliberately not the
     * GitHub API: that allows 60 requests an hour per internet address, and mobile networks
     * share one address between many people, so the API often refuses phones.
     */
    val latestManifest: String get() = "https://github.com/$owner/$repo/releases/latest/download/update.json"
    val releasesPage: String get() = "https://github.com/$owner/$repo/releases"

    fun releasePage(tag: String): String = "$releasesPage/tag/$tag"
    fun assetUrl(tag: String, file: String): String = "$releasesPage/download/$tag/$file"
}
