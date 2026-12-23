package io.github.sajeyks.greencost.core.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseTest {
    private val sha = "a".repeat(64)
    private val release = updateJson.decodeFromString(
        GitHubRelease.serializer(),
        """
        {"tag_name":"v1.3.0","name":"1.3.0","html_url":"https://github.com/Sajeyks/greencost/releases/tag/v1.3.0",
         "draft":false,"prerelease":false,"extra":1,
         "body":"## What's new\n- Reads **Pochi** fees\n- Import PDF statements\nThanks!",
         "assets":[{"name":"greencost.apk","browser_download_url":"https://x/greencost.apk","size":6400000},
                   {"name":"update.json","browser_download_url":"https://x/update.json","size":120}]}
        """.trimIndent(),
    )
    private val manifest = UpdateManifest(versionCode = 13, versionName = "1.3.0", apk = "greencost.apk", sha256 = sha)

    @Test fun `newer release becomes an update`() {
        val u = pickUpdate(release, manifest, installedCode = 12, sdk = 34)!!
        assertEquals("https://x/greencost.apk", u.apkUrl)
        assertEquals(listOf("Reads Pochi fees", "Import PDF statements"), u.notes)
    }

    @Test fun `same or older version is ignored`() {
        assertNull(pickUpdate(release, manifest, installedCode = 13, sdk = 34))
    }

    @Test fun `pre-releases, bad checksums and missing assets are ignored`() {
        assertNull(pickUpdate(release.copy(prerelease = true), manifest, 1, 34))
        assertNull(pickUpdate(release, manifest.copy(sha256 = "nothex"), 1, 34))
        assertNull(pickUpdate(release, manifest.copy(apk = "other.apk"), 1, 34))
        assertNull(pickUpdate(release, manifest.copy(minSdk = 40), 1, 34))
    }
}
