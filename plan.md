# GreenCost — plan

An Android app that reads M-Pesa messages on the phone, adds up every transaction fee back to the oldest message it can find, and turns it into a shareable "Wrapped" plus clear insights. Open source, released on GitHub.

Design canvas: https://claude.ai/artifact/1CWyh5Zwic5YZopz8GdJf4 (brand, entry flow, Wrapped stories, dashboard, timeline, share, settings, update sheet).

---

## 1. Principles

- **On-device only.** No account, no server, no analytics that carry message content. Works offline.
- **Trust the message, not a tariff table.** Every outgoing M-Pesa SMS states its own `Transaction cost`. That number is the source of truth for fees. Tariff tables are only a fallback when a message doesn't state one.
- **Never double count.** Every transaction is keyed by its M-Pesa receipt code. SMS, PDF statements and rescans all merge on that key.
- **Explain everything.** Each number in the UI can be tapped to show the messages behind it.
- **Shares always carry the download link.**

## 2. Before the first release (can't be changed later)

- [x] App ID is `io.github.sajeyks.greencost`. Android treats a new ID as a different app, so this never changes.
- [ ] Create the release signing key with `scripts/setup-signing.sh` (README › Releases). GitHub secrets are write-only and are **not** a backup: keep the `.jks` and both passwords in a password manager plus one offline copy. **If this key is lost, no existing install can ever be updated.**
- [x] Public download link: `https://sajeyks.github.io/greencost` (GitHub Pages from `docs/`). It is printed on every share card.
- [ ] Turn on GitHub Pages (Settings › Pages › branch `main`, folder `/docs`).

## 3. Architecture

| Layer | Choice |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3 with one GreenCost theme (light + dark, following the phone, overridable in Settings › Appearance). Brand green `#2CB34A` with **white bold text (≥15px)** on it; green used as text is `#1A7F32` (light) / `#5BD176` (dark); fees violet `#7A3FD1` (dark mode `#9B6BFF`, violet text `#6A35C2` / `#B79CFF`). Violet replaced coral because coral and the brand green look almost the same to colour-blind users; all app screens read colours from the theme only (tokens listed on the canvas Theme board). Wrapped stories are the one place with free per-slide colours. |
| Charts | Hand-drawn in Compose `Canvas` (bars, heatmap, 100-square grid). No chart library needed. |
| Storage | Room (SQLite). Optional SQLCipher later. |
| Background | `BroadcastReceiver` for `SMS_RECEIVED` (live tracking) + `WorkManager` for full scans, nightly catch-up, update checks |
| PDF | PdfBox-Android (`com.tom-roush:pdfbox-android`), opens password-protected statements |
| Share images | Render a Compose layout to a `Bitmap` at 1080×1920 / 1080×1080 / 1200×675, share through `FileProvider` |
| Build flavors | `github` (has the self-updater) and `play` (no updater, in case we ever go to Play) |

Gradle modules (each shared unit lives once; features never depend on each other, the app module is where they meet):

| Module | What it owns |
|---|---|
| `core:model` | Transaction, Money, kinds, AppInfo, AppLink |
| `core:parser` | SMS and PDF-statement parsers (pure Kotlin, heavily tested) |
| `core:insights` | Every calculation: fee summary, Fuliza, Wrapped, dashboard, timeline, savings |
| `core:database` · `core:datastore` | Room store, preferences |
| `core:sms` · `core:pdf` | Inbox reader, PDF text reader |
| `core:data` | Repositories, the one merge rule, scan manager, statement import, CSV export |
| `core:designsystem` · `core:ui` | Theme, components, icons; formatters and shared rows |
| `core:share` | Share cards (one renderer, link + QR on every card), outlets, share sheet |
| `core:notifications` · `core:sync` | Channels; SMS receiver, daily worker, monthly recap |
| `core:updater` | GitHub release check, verified download, PackageInstaller |
| `feature:onboarding` · `wrapped` · `insights` · `timeline` · `transactions` · `settings` · `update` | The screens |

## 4. Parsing M-Pesa messages

### 4.1 Reading
- Query `content://sms/inbox` where `address` is `MPESA` (also match `M-PESA` and case variants), oldest first, in pages. Show progress (the Scan screen).
- Long messages are usually already joined in the inbox; still handle a message cut off before `Transaction cost`.
- Store the raw body with each parsed transaction so we can re-parse after parser fixes without re-reading the inbox.

### 4.2 What we pull from every message
`receiptCode`, `type`, `amount`, `fee`, `counterparty` (name, phone, till/paybill number, account), `dateTime`, `balanceAfter`, `source` (SMS/PDF), `rawText`, `parserVersion`, `feeIsEstimated`.

### 4.3 Message types to cover

| Type | Fee | Notes |
|---|---|---|
| Send money (to phone) | stated | `sent to NAME 07XX… on … Transaction cost, KshX` |
| Pochi la Biashara | stated | Looks like send money to a name, no phone number. Own category under "Till & Pochi". |
| Buy goods (till) | stated, often 0 | **Not always free.** Some tills charge the customer. We read the stated cost and never assume 0. |
| Paybill | stated, often 0 | Some billers pass the charge on. Same rule. |
| Withdraw at agent / ATM | stated | `Withdraw KshX from AGENT…` |
| M-Pesa to bank / bank to M-Pesa | stated or none | Incoming from bank = no fee for us |
| Received money | none | Counts toward "money in", never fees |
| Airtime / bundles | usually none | Counted as spend, not as a fee |
| Fuliza | access fee (stated) + daily charges (never stated) | Own category and own Wrapped story; see §4.5. Always shown next to fees as an **all-in** total. |
| M-Shwari / KCB M-Pesa / Lock savings | usually none | Transfers in and out of savings. Not "money moved out". |
| Global / international transfers | stated | Category "International" |
| Reversals | negative | Undo the original transaction and its fee, linked by receipt code |
| Failed / insufficient funds / wrong PIN / cancelled | none | Ignored before any matcher runs |
| Notices: low balance, PIN changed, OTP/verification codes, Fuliza limit changes, money requests, reminders, promos, Bonga, safety warnings | — | Ignored, but only after every matcher fails, so a real transaction that mentions one of these words is still read |

### 4.4 How the parser works
- One small matcher per message type: a regex for the shape plus field extractors. Ordered, first match wins.
- Amounts: strip `Ksh`/`KES`, commas, spaces. Dates: handle `d/M/yy` and `d/M/yyyy`, 12-hour time.
- Anything with a receipt code or "Confirmed" that matches nothing goes to **"Not understood"** (count on the Ready screen; Settings › SMS inbox › "Help read N messages").
- **Help read these** (`feature:unknown`): each message is shown already redacted (`MessageRedactor`: codes → `XXXXXXXXXX`, digits → `#`, ALL-CAPS names → `NAME`, emails → `EMAIL`) in an editable box. The user taps what it is (Sent money, Paid a till or paybill, Withdrew cash, Received, Airtime, Fuliza, Savings or loan, Something else, Not a transaction) and then:
  - **Send on GitHub** opens the repo's `sms-format.yml` issue form pre-filled (kind, redacted message, app + parser version). One more tap to submit.
  - **Send another way** opens the share sheet with the same text.
  - **Not a transaction** hides it locally (it stops counting as not understood) and can optionally be reported too.
  - Rescans keep the user's choice; a later parser that understands or ignores the message clears it.
- **Fee fallback** (`FeeEstimator`): if an outgoing transaction states no cost, use the stated fee of the user's own nearest-in-time transaction of the same kind in the same amount band (within 2 years). No tariff table is invented. Marked `feeEstimated` and shown with "~" and a note in the detail. Airtime is never estimated.

### 4.5 Fuliza (the hidden cost)
- Draw messages state the amount, the **access fee** and the new outstanding balance. Repayment messages state how much of your incoming money went to Fuliza.
- **Daily charges are never stated anywhere.** Per borrowing cycle (from first draw until outstanding = 0): `true cost = total repaid − total drawn`; `daily charges = true cost − access fees`.
- An open cycle (not yet repaid) uses the published daily-charge table to estimate, marked "~".
- Also track: times used, days spent owing, longest stretch, cost per KSh 1,000 borrowed.
- Fuliza draws used to pay a transfer also carry that transfer's normal transaction cost; that stays under fees, not Fuliza.

### 4.6 Test corpus (needed from us, not guessable)
- Collect real message samples for every type above, from several years (formats changed over time).
- Redact them (names → `JOHN DOE`, phones → `0700000000`, keep shape, amounts and codes) and commit them as fixtures in `parser/src/test/resources/`.
- Every parser change runs against the whole corpus in CI. Target: 99%+ of M-Pesa messages understood, 100% of fees exact where stated.

## 5. Data model and deduplication

```
Transaction(
  receiptCode  TEXT PRIMARY KEY,    -- e.g. SLK4H7XYZ1
  type, amount, fee, feeIsEstimated,
  counterpartyName, counterpartyId, account,
  occurredAt, balanceAfter,
  sources      -- bit flags: SMS | PDF
  rawSms, pdfRowRef, parserVersion
)
ImportBatch(id, kind SMS|PDF, file name, period covered, added, merged, conflicts, createdAt)
```

**Merge rule (same for rescans, live tracking and PDFs):**
1. Look up `receiptCode`.
2. Not found → insert.
3. Found → keep one row. Add the new source to `sources`. Fill only empty fields. If an estimated fee meets a stated fee, the stated one wins.
4. Amount or fee **disagree** → keep the PDF figure (it's the official statement), keep both raw values, and list it under "Conflicts" in the import summary.

Rescanning, importing the same PDF twice, or importing overlapping statements can therefore never inflate totals.

**Gap check:** each transaction carries `balanceAfter`. Walking in time order, if `previous balance ± amount − fee ≠ balance`, a transaction is missing there. The timeline shows it as a gap and suggests a statement for that period.

## 6. PDF statements (phase 2)

- User picks a PDF (Storage Access Framework, no storage permission needed) and enters the statement password. The password is used in memory only, never saved.
- Extract text with positions, rebuild the table rows: `Receipt No · Completion Time · Details · Status · Paid In · Withdrawn · Balance`.
- In statements, **the fee is a separate row with the same receipt number** (details like "…Charge"). Group rows by receipt: main row + charge row = one transaction with its fee.
- Run the merge rule from §5. Show a summary before saving: "Jan 2019 – Jun 2021 · 1,203 new · 412 already known · 0 conflicts".
- Handle both full statements and the shorter "mini" ones; reject non-M-Pesa PDFs with a clear message.
- Show which months came from PDF vs SMS on the timeline.

## 7. Auto-updates from GitHub releases

Releases are signed APKs attached to GitHub Releases. The `github` flavor updates itself:

1. **Check:** a `WorkManager` job (daily, on any network, plus on app open at most once a day) calls
   `GET https://api.github.com/repos/<owner>/greencost/releases/latest` (no token needed; 60 requests/hour per IP is plenty).
2. **Compare:** tags are `v1.3.0`; we also publish `versionCode` in a small `update.json` asset so comparison is exact. Skip drafts and pre-releases unless the user opts into beta.
3. **Show** the update sheet (design F) with the release notes.
4. **Download** the APK asset with `DownloadManager`/WorkManager into app storage.
5. **Verify:** compare its SHA-256 with the checksum in `update.json`, and check the APK's signing certificate matches the installed app's (`PackageManager` signing info). Android also refuses an update signed with a different key, so a tampered APK can't install.
6. **Install** with `PackageInstaller` sessions. Needs `REQUEST_INSTALL_PACKAGES`; the first time, Android asks the user to allow "Install unknown apps" for GreenCost, after that it's one tap. On Android 12+ we request `USER_ACTION_NOT_REQUIRED`, which lets later updates go through without a prompt when the OS allows it; otherwise it falls back to the usual confirm.
7. **Release pipeline** (GitHub Actions on tag push): run tests → build signed release APK → compute SHA-256 → write `update.json` → create the GitHub Release with APK + `update.json` + notes from the changelog.

Also works with Obtainium and can be listed on F-Droid / IzzyOnDroid later, which have their own update mechanisms.

**Why not Google Play first:** Play only allows `READ_SMS` for a short list of approved uses and reviews each app by hand. A fee tracker might qualify as SMS-based money management, but approval isn't guaranteed, and Play doesn't allow apps to update themselves. GitHub releases avoid both problems; the `play` flavor keeps that door open.

## 8. Sharing

- Outlets: **WhatsApp, Instagram (Stories + feed), X, Facebook**, Save image, and the system share sheet for everything else.
- Formats: Story 9:16, Square 1:1, Post 16:9. Optional "Hide my amounts" that shows only ratios and percentages.
- **The link is always baked into the image** (text + QR code in the footer), because some outlets drop captions:

| Outlet | Image | Caption with link |
|---|---|---|
| WhatsApp | yes | yes (prefilled) |
| X | yes | yes (prefilled) |
| Instagram Stories | yes | no: Instagram doesn't allow prefilled text or link stickers, so the link on the image is what carries it |
| Facebook | yes | no: the Facebook app ignores prefilled text, so again the image carries it |
| Others (Telegram, Signal, email…) | yes | yes |

- Caption template: `I've paid KSh 19,740 in M-Pesa fees since 2021 (KSh 14 of every 1,000 I sent). See yours: <link>`
- **The link:** a GitHub Pages site (`<owner>.github.io/greencost`, or a custom domain later) with a "Download for Android" button pointing to the stable URL `https://github.com/<owner>/greencost/releases/latest/download/greencost.apk`. One link that never changes, always serves the latest version, and has a proper preview image when pasted.

## 9. Wrapped: periods and stories

**Periods.** Wrapped always covers a closed, named period; the dashboard is the always-open, live view.

| Wrapped | When it appears | Covers |
|---|---|---|
| **All-time** | First run, and any time from the Wrapped tab | Earliest message → today |
| **Year (e.g. "2026 Wrapped")** | Unlocks 1 December with a notification ("so far" badge), becomes final on 1 January | 1 Jan → 31 Dec |
| **Past years** | Any time, from Timeline › "Pick another year" | That calendar year |
| Monthly recap | Notification on the 1st (not a full story) | Last month |

Why: a named period makes numbers comparable year to year and gives people a moment to share (December, like other Wrapped products). Keeping one Wrapped open forever would mean the totals change every day and lose that moment.

**Stories (6):** 1 Total fees · 2 Fee per KSh 1,000 moved · 3 Where the fees came from · 4 Fuliza, the hidden cost (access fees vs daily charges, days owing, all-in total; skipped if never used) · 5 Your typical month (average, month-of-year pattern, growth per year) · 6 Your peaks (peak year, month, day: fee, money moved, and what it went on).

**Hide my amounts:** one switch in the share sheet that every story's Share button opens; the choice is remembered for all cards. Each story has an amount-free version (ratios, percentages, counts, days). Names and phone numbers never appear on any share card.
A year Wrapped swaps the year-level parts of stories 4–5 for months and days within that year (peak month, peak day, peak week).

## 10. Insights to compute

- Total fees, fees per day, transactions, transactions with a fee, average fee.
- **Fee per KSh 1,000 moved out** (fees ÷ money out × 1,000), overall, per period, per type.
- Breakdown by type: Send money, Withdrawals, Paybill, Till & Pochi, Bank & other, Fuliza (own card: access fees, daily charges, days owing, cost per KSh 1,000 borrowed; plus an all-in total next to fees), International.
- Over time: by week (30D), month (6M, 1Y), year (All); month × year heatmap for long histories.
- Average month (all time and per year), month-of-year pattern.
- Peaks: year, month, day and week by fees, each with money moved and the mix of types. Priciest single fee, most-paid counterparty.
- "What would have saved you money": small withdrawals that could have been till payments; transfers just over a fee band; frequent small sends that could be grouped.
- Data coverage: first message date, months with no data, estimated vs stated fees.

## 11. Milestones

1. ✅ **Foundations** — real app ID, theme from the design, bottom-bar navigation (Wrapped · Insights · Timeline · Settings), Room schema with migrations, CI.
2. 🟡 **Parser + corpus** — SMS parser for all §4.3 types, non-transaction notices ignored, PDF statement parser, "Not understood" store with user-assisted reporting. Still needs real redacted SMS fixtures and the real sample statement (on its way), Fuliza especially.
3. ✅ **First run** — splash, welcome, one SMS prompt (read + receive), denied, no-messages, scan with progress, Ready screen.
4. ✅ **Wrapped** — All-time and per-year Wrapped (years unlock 1 Dec, "so far" until 31 Dec), six stories, auto-advance, tap/hold controls, screen-reader mode, Share on every story, Wrapped tab.
5. ✅ **Insights** — dashboard with 30D/6M/year/All, change vs the period before, fee per KSh 1,000, tappable fee bars, where fees came from, Fuliza card, "what would have saved you money", latest fees; Timeline heatmap, year table, peaks; tap a month → its transactions → the original message.
6. ✅ **Live tracking** — SMS receiver, daily catch-up, monthly recap and Wrapped-ready notifications, a one-time nudge to allow notifications.
7. ✅ **Sharing** — card renderer (Story/Square/Post at full resolution), link + QR on every card, captions with the link, WhatsApp/Instagram/X/Facebook/Save/More, remembered "Hide my amounts", landing page in `docs/`.
8. 🟡 **Releases & auto-update** — `github`/`play` flavours, updater (checksum + signer check, PackageInstaller), update sheet, release workflow writing `update.json`. Left: create the signing key and secrets, enable Pages, push tag `v0.1.0`.
9. ✅ **PDF statements** — import with password (used once, never stored), same merge rule, "already recorded" count, import list, months from PDFs on the Timeline.
10. ✅ **Filling holes** — "Help read these" with redacted one-tap reports, balance-based gap check on the Timeline ("N stretches are missing records" → add a statement), fee fallback from the user's own history.
11. **Later** — Swahili, home-screen widget, encrypted database. Done early: dark/light option, CSV export.

## 12. Open questions

- Swahili alongside English from v1?
- Collecting redacted message samples: who provides them, and how many years back can we get.
