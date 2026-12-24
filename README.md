<p align="center">
  <img src="docs/logo.svg" width="88" alt="">
</p>

<h1 align="center">GreenCost</h1>

<p align="center"><strong>Is M-Pesa a big hidden cost, or not?</strong><br>
An open-source experiment. GreenCost adds up every fee and Fuliza charge on your phone, back to your oldest message, so you can see for yourself.</p>

<p align="center">
  <a href="https://github.com/Sajeyks/greencost/releases/latest/download/greencost.apk"><strong>⬇ Download for Android</strong></a>
  ·
  <a href="https://sajeyks.github.io/greencost">Website</a>
  ·
  <a href="https://github.com/Sajeyks/greencost/releases">All releases</a>
</p>

<p align="center">
  <a href="https://github.com/Sajeyks/greencost/releases"><img src="https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FSajeyks%2Fgreencost%2Fstats%2Fdownloads.json" alt="Downloads"></a>
  <a href="https://github.com/Sajeyks/greencost/releases/latest"><img src="https://img.shields.io/github/v/release/Sajeyks/greencost?color=2CB34A&label=latest" alt="Latest release"></a>
</p>

<p align="center"><sub>Every release is scanned on VirusTotal: the report link is at the bottom of each <a href="https://github.com/Sajeyks/greencost/releases/latest">release's notes</a>. <a href="#check-it-yourself">How to check your download</a>.</sub></p>

<p align="center">
  <img src="docs/screenshots/insights.png" width="23%" alt="Insights: fees paid, fee per KSh 1,000 sent and money moved out">
  <img src="docs/screenshots/wrapped.png" width="23%" alt="Wrapped story: how much M-Pesa has charged you since your first message">
  <img src="docs/screenshots/timeline.png" width="23%" alt="Timeline: a heatmap of fees for every month of every year">
  <img src="docs/screenshots/share.png" width="23%" alt="Share sheet with a ready-made card for WhatsApp, Instagram, X and Facebook">
</p>

## The experiment

M-Pesa fees are small one at a time, so nobody adds them up. GreenCost does, from the messages already on your phone, and shows the total next to what you moved, as **fee per KSh 1,000 sent**.

There's no verdict built in. For some people the total is pocket change; for others it's a month's rent. **Your findings are your own**, and they depend on how you use M-Pesa.

## What it shows you

- **Every fee, added up.** Send money, withdrawals, paybill, till and Pochi, read from each message's own "Transaction cost".
- **What Fuliza really cost.** Access fees plus the daily charges no SMS ever states, worked out from what you borrowed and repaid.
- **Fee per KSh 1,000 sent.** One number for how much M-Pesa takes from every thousand you move.
- **Your Wrapped.** All-time, and a new one every December: your total, your priciest habits, your peak month and day.
- **Insights and Timeline.** Last 30 days to all time, fees by month, where they came from, and every transaction with its original message.
- **Older years from PDF statements.** Add a password-protected M-Pesa statement for years your SMS no longer has. Nothing is counted twice.
- **Cards made for sharing.** Story, square and post sizes for WhatsApp, Instagram, X and Facebook, with "Hide my amounts" to share only ratios and percentages.

## Private by design

- No account, no server, no ads, no analytics.
- Reads only messages from MPESA, and never sends SMS.
- Everything stays in the app's private storage on your phone.
- The app goes online only to check GitHub for its own updates.
- A statement's password is used once to open it and never saved.

Full details: [privacy policy](https://sajeyks.github.io/greencost/privacy.html).

## Installing

1. On your Android phone (Android 8 or newer), tap **[Download for Android](https://github.com/Sajeyks/greencost/releases/latest/download/greencost.apk)**.
2. Open `greencost.apk`. If Android asks, allow installs from your browser.
3. If Google Play Protect says *App scan recommended*, tap **Scan app**. A few seconds later it says *This app looks safe*; tap **Install**. Play Protect checks every app from outside the Play Store that reads SMS, because scam apps abuse that permission. GreenCost reads only MPESA messages and keeps everything on your phone; the code is all here to check.
4. Open GreenCost and allow SMS access. Your numbers are ready in under a minute.

**If it says "App blocked to protect your device" with only an OK button:** in Kenya and some other countries, Android blocks any app that reads SMS when it's installed from a browser, WhatsApp or a files app, and scanning doesn't help. To install anyway, pause Play Protect for a minute:

1. Tap **OK**, open the **Play Store**, tap your profile picture, then **Play Protect**.
2. Tap the settings gear and turn off **Scan apps with Play Protect**.
3. Open `greencost.apk` again and install it.
4. Turn **Scan apps with Play Protect** back on. GreenCost stays installed.

Only do this for an app you've decided to trust, and switch scanning back on straight away.

GreenCost updates itself: when a new release is out, it offers to install it.

### Check it yourself

You don't have to take my word that the app is clean. Every [release](https://github.com/Sajeyks/greencost/releases) lists the SHA-256 fingerprint of its APK and a link to its VirusTotal report, where dozens of antivirus engines have scanned it.

To check the file you actually downloaded, upload it at [virustotal.com](https://www.virustotal.com) and compare the SHA-256 on the report's Details tab with the one on the release page. If they match, it's the same file GitHub built from this code. VirusTotal may say the file is an archive with more than one file inside: that's normal for an APK, so upload it anyway.

## Questions

**Is it safe to give it SMS access?**
GreenCost only reads messages from MPESA, keeps everything on your phone and has no server to send anything to. The code is all here to check.

**Why isn't it on the Play Store?**
It's distributed straight from GitHub for now. Every release is built from this code and signed with the same key, and the app checks both before updating.

**My older messages are gone. Can it still count them?**
Yes. Download your M-Pesa statement as a PDF and import it from Settings. Transactions already counted from SMS are recognised and skipped.

**Why don't the numbers match my M-Pesa balance?**
GreenCost counts fees and money sent, not your balance. If messages were deleted, the Timeline points out the stretches where records are missing.

## Share it

Curious what M-Pesa costs your friends? Send them GreenCost:
[WhatsApp](https://wa.me/?text=Is%20M-Pesa%20a%20big%20hidden%20cost%3F%20GreenCost%20adds%20up%20every%20fee%20in%20your%20M-Pesa%20messages%2C%20on%20your%20phone.%20Free%20and%20open%20source.%20https%3A%2F%2Fsajeyks.github.io%2Fgreencost%2F) ·
[X](https://x.com/intent/post?text=Is%20M-Pesa%20a%20big%20hidden%20cost%3F%20GreenCost%20adds%20up%20every%20fee%20in%20your%20M-Pesa%20messages%2C%20on%20your%20phone.%20Free%20and%20open%20source.&url=https%3A%2F%2Fsajeyks.github.io%2Fgreencost%2F) ·
[Facebook](https://www.facebook.com/sharer/sharer.php?u=https%3A%2F%2Fsajeyks.github.io%2Fgreencost%2F) ·
[Telegram](https://t.me/share/url?url=https%3A%2F%2Fsajeyks.github.io%2Fgreencost%2F&text=Is%20M-Pesa%20a%20big%20hidden%20cost%3F%20GreenCost%20adds%20up%20every%20fee%20in%20your%20M-Pesa%20messages%2C%20on%20your%20phone.) ·
[LinkedIn](https://www.linkedin.com/sharing/share-offsite/?url=https%3A%2F%2Fsajeyks.github.io%2Fgreencost%2F)

## Follow

Made by Sajeyks. Follow along on [X @ahsam254](https://x.com/ahsam254) and [TikTok @ahsam_254](https://www.tiktok.com/@ahsam_254).

GreenCost is an experiment, not a finished product, and may get things wrong. Found a bug or a message it doesn't read? [Open an issue](https://github.com/Sajeyks/greencost/issues). Code contributions aren't being taken right now. Building it yourself: see [DEVELOPING.md](DEVELOPING.md).

## Licence

[MIT](LICENSE). Fonts: Space Grotesk, Inter and JetBrains Mono, under the SIL Open Font License.

GreenCost is an independent project, not affiliated with Safaricom or M-Pesa.

Powered by [sajeykslabs](https://sajeykslabs.com)
