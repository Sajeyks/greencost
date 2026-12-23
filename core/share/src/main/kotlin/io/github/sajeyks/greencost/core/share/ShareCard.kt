package io.github.sajeyks.greencost.core.share

/** Text with a version for "Hide my amounts", which keeps ratios, percentages and counts only. */
data class Masked(val shown: String, val hidden: String = shown) {
    fun pick(hide: Boolean): String = if (hide) hidden else shown
}

/** A small figure on the card. When amounts are hidden, a count may stand in, with its own label. */
data class CardStat(val value: Masked, val label: String, val hiddenLabel: String = label) {
    fun label(hide: Boolean): String = if (hide) hiddenLabel else label
}

/** Card backgrounds. Brand green by default; Fuliza cards are violet like the fee colour. */
enum class CardTone { GREEN, VIOLET }

/** Image sizes, in pixels. */
enum class CardFormat(val label: String, val widthPx: Int, val heightPx: Int) {
    STORY("Story", 1080, 1920),
    SQUARE("Square", 1080, 1080),
    POST("Post", 1200, 675),
}

/**
 * What one share card says. Never carries names or phone numbers: cards are built from
 * totals, ratios and dates only. The app link is added by the renderer, not stored here.
 */
data class ShareCard(
    /** Stable name for the image file, e.g. "wrapped-2026-total". */
    val id: String,
    val tone: CardTone,
    val eyebrow: String,
    val headline: Masked,
    /** Reads as a sentence after the headline. */
    val sub: Masked,
    /** Bar heights 0..1, oldest first. Empty for no chart. */
    val bars: List<Float>,
    val stats: List<CardStat>,
    /** What the sheet calls this card: "your Wrapped", "your fees". */
    val sheetTitle: String,
) {
    /** The message sent along with the image. Always ends with the download link. */
    fun caption(hide: Boolean, link: String): String =
        "${headline.pick(hide)} ${sub.pick(hide)} Find out yours, free: $link"
}
