# GreenCost

How much has M-Pesa cost you? GreenCost reads the M-Pesa messages already on your Android phone, adds up every fee back to your oldest message, and turns it into a Wrapped you can share.

**Download:** https://sajeyks.github.io/greencost

- Every fee, from the message's own `Transaction cost`. Fuliza's real cost too, including the daily charges no SMS states.
- Fee per KSh 1,000 sent: what M-Pesa takes from every thousand.
- Wrapped: All-time, and a new one each December.
- Insights, Timeline heatmap, and every transaction with its original message.
- Import password-protected M-Pesa PDF statements for years your SMS no longer has. Nothing is counted twice.
- Share cards for WhatsApp, Instagram, X and Facebook. Every card carries the download link and a QR code, and "Hide my amounts" keeps only ratios and percentages.
- Nothing leaves the phone. GreenCost reads only messages from MPESA and never sends SMS.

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

## Privacy

GreenCost has no account, no server and no analytics. Messages are read on the phone and stored only in the app's private database. The GitHub build goes online only to check for its own updates. PDF statement passwords are used once to open the file and never stored.

## Licence

MIT. Fonts: Space Grotesk, Inter and JetBrains Mono under the SIL Open Font License. Not affiliated with Safaricom or M-Pesa.
