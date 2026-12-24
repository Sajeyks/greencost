package io.github.sajeyks.greencost.core.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseTest {
    private val sha = "a".repeat(64)
    private val config = UpdateConfig(enabled = true, owner = "Sajeyks", repo = "greencost", installedVersionCode = 12, installedVersionName = "0.1.2")

    // As the release workflow writes it.
    private val manifest = updateJson.decodeFromString(
        UpdateManifest.serializer(),
        """
        {"versionCode":104,"versionName":"0.1.4","tag":"v0.1.4","apk":"greencost.apk","sha256":"$sha",
         "minSdk":26,"apkSize":9100000,"notes":["Reads Pochi fees","Import PDF statements"],"extra":1}
        """.trimIndent(),
    )

    @Test fun `newer release becomes an update`() {
        val u = pickUpdate(manifest, config, sdk = 34)!!
        assertEquals("https://github.com/Sajeyks/greencost/releases/download/v0.1.4/greencost.apk", u.apkUrl)
        assertEquals("https://github.com/Sajeyks/greencost/releases/tag/v0.1.4", u.pageUrl)
        assertEquals(listOf("Reads Pochi fees", "Import PDF statements"), u.notes)
        assertEquals(9_100_000L, u.apkSize)
    }

    @Test fun `manifests from older releases still work`() {
        // v0.1.0 to v0.1.3 wrote no tag, notes or size.
        val old = updateJson.decodeFromString(
            UpdateManifest.serializer(),
            """{"versionCode":103,"versionName":"0.1.3","apk":"greencost.apk","sha256":"$sha","minSdk":26}""",
        )
        val u = pickUpdate(old, config, sdk = 34)!!
        assertEquals("https://github.com/Sajeyks/greencost/releases/download/v0.1.3/greencost.apk", u.apkUrl)
        assertEquals(emptyList<String>(), u.notes)
    }

    @Test fun `same or older version is ignored`() {
        assertNull(pickUpdate(manifest, config.copy(installedVersionCode = 104), sdk = 34))
    }

    @Test fun `bad checksums, odd file names and newer Android requirements are ignored`() {
        assertNull(pickUpdate(manifest.copy(sha256 = "nothex"), config, 34))
        assertNull(pickUpdate(manifest.copy(apk = "../other.apk"), config, 34))
        assertNull(pickUpdate(manifest.copy(minSdk = 40), config, 34))
    }
}
