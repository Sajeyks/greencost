package io.github.sajeyks.greencost.core.share

import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.insights.WrappedStory
import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import io.github.sajeyks.greencost.core.model.Counterparty
import io.github.sajeyks.greencost.core.ui.Format
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ShareCardsTest {
    private var n = 0
    private fun tx(kind: TransactionKind, amount: Long, fee: Long, at: LocalDateTime) = Transaction(
        key = "R${n++}/TX",
        receiptCode = "R$n",
        kind = kind,
        amount = Money.ofShillings(amount),
        fee = Money.ofShillings(fee),
        counterparty = Counterparty(name = "JANE WANJIKU", phone = "0712345678"),
        occurredAt = at,
        sources = setOf(DataSource.SMS),
        parserVersion = 1,
    )

    private val all = listOf(
        tx(TransactionKind.SEND_MONEY, 1_000, 13, LocalDateTime.of(2025, 3, 2, 10, 0)),
        tx(TransactionKind.WITHDRAW, 500, 29, LocalDateTime.of(2025, 6, 8, 10, 0)),
        tx(TransactionKind.SEND_MONEY, 2_000, 33, LocalDateTime.of(2026, 1, 9, 10, 0)),
    )
    private val report = WrappedReport.build(all, WrappedPeriod.AllTime, LocalDate.of(2026, 12, 23))!!

    @Test
    fun everyStoryHasACardWithoutNamesOrPhones() {
        WrappedStory.listFor(report).forEach { story ->
            val card = ShareCards.forStory(report, story)
            listOf(true, false).forEach { hide ->
                val text = listOf(card.eyebrow, card.headline.pick(hide), card.sub.pick(hide)) +
                    card.stats.flatMap { listOf(it.value.pick(hide), it.label(hide)) }
                text.forEach {
                    assertFalse("$story shows a name: $it", it.contains("JANE", ignoreCase = true))
                    assertFalse("$story shows a phone: $it", it.contains("0712"))
                }
            }
        }
    }

    @Test
    fun hiddenCardsShowNoAmounts() {
        WrappedStory.listFor(report).filter { it != WrappedStory.PER_1000 }.forEach { story ->
            val card = ShareCards.forStory(report, story)
            val text = listOf(card.headline.hidden, card.sub.hidden) + card.stats.map { it.value.hidden }
            // A fee per KSh 1,000 is a ratio, so it may stay; plain totals may not.
            text.filterNot { it.contains("per") }.forEach {
                assertFalse("$story leaks ${Format.ksh(report.summary.totalFees)} in: $it", it.contains(Format.ksh(report.summary.totalFees)))
            }
        }
    }

    @Test
    fun captionAlwaysEndsWithTheLink() {
        val card = ShareCards.forStory(report, WrappedStory.TOTAL)
        assertTrue(card.caption(hide = false, link = "https://sajeyks.github.io/greencost").endsWith("https://sajeyks.github.io/greencost"))
        assertTrue(card.caption(hide = true, link = "https://x.y").endsWith("https://x.y"))
    }

    @Test
    fun totalCardWording() {
        val card = ShareCards.forStory(report, WrappedStory.TOTAL)
        assertEquals("KSh 75", card.headline.shown)
        assertEquals("My M-Pesa fees · 2025–2026", card.eyebrow)
        assertTrue(card.sub.shown.startsWith("paid in M-Pesa fees since 2025."))
        // 75 / 3,500 = 2.1%
        assertEquals("2.1%", card.headline.hidden)
    }
}
