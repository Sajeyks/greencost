package io.github.sajeyks.greencost.core.insights

/** The Wrapped stories, in order. Shared by the player and the share cards. A story with nothing to say is left out rather than shown empty. */
enum class WrappedStory {
    TOTAL,
    PER_1000,
    CATEGORIES,
    FULIZA,
    TYPICAL_MONTH,
    PEAKS;

    companion object {
        fun listFor(r: WrappedReport): List<WrappedStory> = entries.filter { story ->
            when (story) {
                TOTAL -> true
                PER_1000 -> r.summary.feePer1000 != null
                CATEGORIES -> r.categories.isNotEmpty()
                FULIZA -> r.showFuliza
                TYPICAL_MONTH -> r.typicalMonth != null && r.summary.totalFees.isPositive
                PEAKS -> r.peaks.isNotEmpty()
            }
        }
    }
}
