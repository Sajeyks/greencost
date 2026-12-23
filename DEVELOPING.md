# Developing GreenCost

Notes for building and releasing the app. For what the app does, see the [README](README.md); the full design and roadmap are in [plan.md](plan.md).

## Building

Needs JDK 17 and the Android SDK (compileSdk 37).

```sh
./gradlew testDebugUnitTest testGithubDebugUnitTest   # unit tests
./gradlew assembleGithubDebug                         # app/build/outputs/apk/github/debug/
```

Two flavours:

| Flavour | Updates | Network |
|---|---|---|
| `github` | Updates itself from GitHub releases (checksum and signing key are checked) | Only to fetch GreenCost's own releases |
| `play` | Left to the store | None |

The code is split into modules (`core:*` for shared units, `feature:*` for screens; features never depend on each other). See `plan.md` §3 for the map.

## Releases

Installed apps update to the newest GitHub release, so **every release must be signed with the same key**. If that key is lost, no installed copy can ever update again: keep an offline backup.

One-time setup:

1. Create the key and load the secrets: `scripts/setup-signing.sh`. It asks for a password (typed only by you), creates `~/greencost-release.jks`, and sets the four Actions secrets with the GitHub CLI, or tells you what to paste at Settings › Secrets and variables › Actions:
   - `GREENCOST_KEYSTORE_BASE64`: the key file, base64-encoded
   - `GREENCOST_KEYSTORE_PASSWORD`, `GREENCOST_KEY_PASSWORD`, `GREENCOST_KEY_ALIAS` (`greencost`)

   **Back up the key yourself.** GitHub secrets are write-only: nobody, not even you, can download them again. Keep the `.jks` and the password in a password manager plus one offline copy. If the key is lost, installed copies can never be updated.
2. Turn on GitHub Pages: Settings › Pages › Deploy from branch `main`, folder `/docs`.
3. Optional: add a `VIRUSTOTAL_API_KEY` secret (free key from your VirusTotal profile › API key). Each release then sends its APK to VirusTotal, so the report link in the release notes works. Without it, upload the APK at virustotal.com by hand. For a release made before the key was set (or when VirusTotal was down), run Actions › "VirusTotal for a release" › Run workflow with its tag.

To sign locally instead, create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=greencost.jks
storePassword=…
keyAlias=greencost
keyPassword=…
```

To publish a release:

1. Write the notes in `.github/release-notes/vX.Y.Z.md`. Lines starting with `- ` appear in the app's update sheet.
2. Tag and push: `git tag v0.1.0 && git push origin v0.1.0`.

The release workflow runs the tests, builds and verifies the signed APK, writes `update.json` (version code, SHA-256), and creates the release with `greencost.apk`. The download page always points at `releases/latest/download/greencost.apk`.
