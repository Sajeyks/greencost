package io.github.sajeyks.greencost.core.model

/** Facts about this build, provided once by the app module. */
data class AppInfo(
    val versionName: String,
    val versionCode: Int,
    /** Where anyone can get the app. Printed on every share card and caption. */
    val downloadPage: String,
    val sourcePage: String,
    /** True for the GitHub build, which updates itself. */
    val selfUpdates: Boolean,
    /** Where to follow the developer, in the order shown. */
    val socials: List<SocialLink> = emptyList(),
) {
    /** The download page without the scheme, as printed on cards. */
    val shortLink: String get() = downloadPage.removePrefix("https://").removePrefix("http://").trimEnd('/')

    /** The privacy policy, published next to the download page. */
    val privacyPage: String get() = downloadPage.trimEnd('/') + "/privacy.html"
}
