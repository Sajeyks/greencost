package io.github.sajeyks.greencost.core.parser

import io.github.sajeyks.greencost.core.model.Counterparty
import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.FulizaDetails
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.RawMessage
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import io.github.sajeyks.greencost.core.parser.Patterns.AMT
import io.github.sajeyks.greencost.core.parser.Patterns.ON_DATE
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Turns one M-Pesa SMS into a [ParseResult].
 *
 * The fee is always read from the message's own "Transaction cost", never assumed from a tariff.
 * Matchers run in order; the first that matches wins. Add a format by adding a matcher and a fixture.
 */
class MpesaSmsParser(
    private val zone: ZoneId = NAIROBI,
) {
    fun parse(message: RawMessage): ParseResult {
        val body = Patterns.normalize(message.body)
        if (body.isEmpty()) return ParseResult.Ignored("empty")
        if (IGNORE.containsMatchIn(body)) return ParseResult.Ignored("not a completed transaction")

        val ctx = Context(message, body)
        for (matcher in matchers) {
            val tx = matcher(ctx) ?: continue
            return ParseResult.Parsed(tx)
        }
        if (NOTICE.containsMatchIn(body)) return ParseResult.Ignored("notice")
        return if (ctx.receipt != null || body.contains("confirmed", ignoreCase = true)) {
            ParseResult.Unrecognized("no known format")
        } else {
            ParseResult.Ignored("not a transaction")
        }
    }

    private inner class Context(val message: RawMessage, val body: String) {
        val receipt: String? = Patterns.receipt.find(body)?.groupValues?.get(1)?.uppercase()
        val occurredAt: LocalDateTime =
            Patterns.dateTimeIn(body) ?: LocalDateTime.ofInstant(message.receivedAt, zone)
        val fee: Money? = Patterns.money(Patterns.fee.find(body)?.groupValues?.get(1))
        val balance: Money? = Patterns.money(Patterns.balance.find(body)?.groupValues?.get(1))

        fun build(
            kind: TransactionKind,
            amount: Money,
            counterparty: Counterparty? = null,
            fee: Money? = this.fee,
            fuliza: FulizaDetails? = null,
            relatedReceipt: String? = null,
            receiptCode: String? = receipt,
        ) = Transaction(
            key = Transaction.keyFor(receiptCode, kind, message.id),
            receiptCode = receiptCode,
            kind = kind,
            amount = amount,
            fee = fee,
            counterparty = counterparty,
            occurredAt = occurredAt,
            balanceAfter = balance,
            sources = setOf(DataSource.SMS),
            fuliza = fuliza,
            relatedReceipt = relatedReceipt,
            rawText = message.body,
            smsId = message.id,
            parserVersion = VERSION,
        )
    }

    private val matchers: List<(Context) -> Transaction?> = listOf(
        ::fulizaDraw, ::fulizaRepay, ::reversal, ::received, ::withdraw, ::deposit,
        ::airtime, ::savings, ::paybill, ::buyGoods, ::sendMoney,
    )

    private fun fulizaDraw(c: Context): Transaction? {
        val m = FULIZA_DRAW.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        val access = Patterns.money(m.groupValues[2])
        val due = if (m.groupValues[4].isNotEmpty()) {
            Patterns.toDate(m.groupValues[4], m.groupValues[5], m.groupValues[6])
        } else null
        return c.build(
            kind = TransactionKind.FULIZA_DRAW,
            amount = amount,
            fee = access,
            fuliza = FulizaDetails(accessFee = access, outstandingAfter = Patterns.money(m.groupValues[3]), dueDate = due),
        )
    }

    private fun fulizaRepay(c: Context): Transaction? {
        val m = FULIZA_REPAY.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        return c.build(
            kind = TransactionKind.FULIZA_REPAY,
            amount = amount,
            fee = null,
            fuliza = FulizaDetails(fullyRepaid = m.groupValues[2].equals("fully", ignoreCase = true)),
        )
    }

    private fun reversal(c: Context): Transaction? {
        val m = REVERSAL.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[2]) ?: return null
        return c.build(TransactionKind.REVERSAL, amount, fee = null, relatedReceipt = m.groupValues[1].uppercase())
    }

    private fun received(c: Context): Transaction? {
        val m = RECEIVED.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        val (name, phone) = Patterns.splitNamePhone(m.groupValues[2])
        return c.build(TransactionKind.RECEIVED, amount, Counterparty(name = name, phone = phone), fee = null)
    }

    private fun withdraw(c: Context): Transaction? {
        val m = WITHDRAW.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        return c.build(TransactionKind.WITHDRAW, amount, Counterparty(name = m.groupValues[3].trim(), number = m.groupValues[2]))
    }

    private fun deposit(c: Context): Transaction? {
        val m = DEPOSIT.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        return c.build(TransactionKind.DEPOSIT, amount, Counterparty(name = m.groupValues[2].trim()), fee = null)
    }

    private fun airtime(c: Context): Transaction? {
        val m = AIRTIME.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        val forPhone = m.groupValues[2].ifBlank { null }
        return c.build(TransactionKind.AIRTIME, amount, Counterparty(name = "Airtime", phone = forPhone))
    }

    private fun savings(c: Context): Transaction? {
        // "You have transfered Ksh1,000.00 from your KCB M-PESA account" (KCB M-PESA withdrawals)
        SAVINGS_FROM_YOUR.find(c.body)?.let { m ->
            val amount = Patterns.money(m.groupValues[1]) ?: return null
            return c.build(TransactionKind.SAVINGS_OUT, amount, Counterparty(name = m.groupValues[2].trim()))
        }
        val m = SAVINGS.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        val kind = if (m.groupValues[2].equals("to", ignoreCase = true)) TransactionKind.SAVINGS_IN else TransactionKind.SAVINGS_OUT
        return c.build(kind, amount, Counterparty(name = m.groupValues[3].trim()))
    }

    private fun paybill(c: Context): Transaction? {
        val m = PAYBILL.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        return c.build(
            TransactionKind.PAYBILL, amount,
            Counterparty(name = m.groupValues[2].trim(), account = m.groupValues[3].trim()),
        )
    }

    private fun buyGoods(c: Context): Transaction? {
        val m = BUY_GOODS.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        return c.build(TransactionKind.BUY_GOODS, amount, Counterparty(name = m.groupValues[2].trim().trimEnd('.')))
    }

    private fun sendMoney(c: Context): Transaction? {
        val m = SEND.find(c.body) ?: return null
        val amount = Patterns.money(m.groupValues[1]) ?: return null
        val (name, phone) = Patterns.splitNamePhone(m.groupValues[2])
        // Since 2024 most person-to-person sends hide the number, and a Pochi la Biashara
        // payment reads the same, so a send with no number is counted as sent to a person.
        return c.build(TransactionKind.SEND_MONEY, amount, Counterparty(name = name, phone = phone))
    }

    companion object {
        /** Bump when parsing changes, so stored transactions can be re-parsed from their raw text. */
        const val VERSION = 3
        val NAIROBI: ZoneId = ZoneId.of("Africa/Nairobi")

        /** Attempts that never moved money: checked before any matcher. */
        private val IGNORE = Patterns.regex(
            listOf(
                """^failed""",
                """insufficient funds""",
                """(?:do not|don't) have enough""",
                """not enough funds""",
                """(?:wrong|incorrect|invalid) (?:M-PESA )?PIN""",
                """PIN (?:is |has been )?(?:locked|blocked)""",
                """your account balance was""",
                """has been cancell?ed""",
                """(?:was|is|has been) (?:not successful|unsuccessful|declined|rejected)""",
                """could not be (?:completed|processed)""",
                """(?:has )?(?:timed out|expired)\b.*(?:try again|request)""",
            ).joinToString("|"),
        )

        /**
         * Notices from the M-PESA sender that are not transactions: low balance, PIN changes,
         * one-time codes, limit changes, reminders, promotions and safety warnings. Checked only after
         * every matcher has failed, so a real transaction that happens to mention one is still read.
         */
        private val NOTICE = Patterns.regex(
            listOf(
                """balance is (?:low|running low)""",
                """low (?:M-PESA )?balance""",
                """PIN (?:has been |was )?(?:changed|reset|updated|set)""",
                """(?:verification|confirmation|one[- ]time|security) (?:code|PIN|password)""",
                """\bOTP\b""",
                """Fuliza M-PESA limit (?:has been|is now|was) """,
                """limit (?:has been )?(?:increased|reduced|revised|upgraded)""",
                """\breminder\b""",
                """has requested (?:you to (?:pay|send)|Ksh)""",
                """(?:dial|visit) \*\d+#""",
                """never (?:ask|call)""",
                """\bdownload\b.*\bapp\b""",
                """\bBonga\b""",
                """\b(?:offer|promotion|win|congratulations)\b""",
                // Balance and limit enquiries: "Your M-Shwari Deposit Account balance is", "Your KCB M-PESA balance is:"
                """^\w{10}\s+confirmed\s*\.?\s*\.?\s*Your .{0,40}?(?:balance|loan limit) is""",
                """\bloan limit is\b""",
                """start PIN""",
                """M-PESA Assistant was registered""",
                // Money into a business till or Pochi account, not the personal M-PESA wallet
                """New Account balance is""",
                """\bReceive $AMT from""",
                """received Airtime of""",
                // Money sent to someone not registered, waiting to be collected
                """Please withdraw the funds at an M-PESA agent""",
                // "Transaction X has been reversed. Your account balance is now..." (business account)
                """has been reversed\.\s+Your account balance is now""",
                """\bregistered\b.*\bM-PESA\b""",
                """(?:dear customer|welcome to M-PESA)""",
            ).joinToString("|"),
        )
        private val FULIZA_DRAW = Patterns.regex(
            """Fuliza M-PESA amount is $AMT\.?\s*(?:Access Fee|Interest) charged $AMT\.?\s*""" +
                """Total Fuliza M-PESA outstanding amount is $AMT(?: due on (\d{1,2})/(\d{1,2})/(\d{2,4}))?""",
        )
        private val FULIZA_REPAY = Patterns.regex(
            """$AMT from your M-PESA has been used to (fully|partially) pay your outstanding Fuliza""",
        )
        private val REVERSAL = Patterns.regex(
            """Reversal of transaction ([A-Z0-9]{10}) has been successfully reversed.*?$AMT is (?:credited|debited)""",
        )
        private val RECEIVED = Patterns.regex("""You have received $AMT from (.+?) $ON_DATE""")
        private val WITHDRAW = Patterns.regex("""Withdraw $AMT from (\d+) - (.+?)\s*New M-PESA balance""")
        private val DEPOSIT = Patterns.regex("""Give $AMT cash to (.+?)\s*New M-PESA balance""")
        private val AIRTIME = Patterns.regex("""You bought $AMT of airtime(?: for (\d+))?""")
        // M-Pesa spells it both "transferred" and "transfered".
        private val SAVINGS = Patterns.regex("""$AMT transferr?ed (to|from) (.+?) account""")
        private val SAVINGS_FROM_YOUR = Patterns.regex("""transferr?ed $AMT from your (.+?) account""")
        private val PAYBILL = Patterns.regex("""$AMT sent to (.+?) for account (.+?) $ON_DATE""")
        private val BUY_GOODS = Patterns.regex("""$AMT paid to (.+?) $ON_DATE""")
        private val SEND = Patterns.regex("""$AMT sent to (.+?) $ON_DATE""")
    }
}
