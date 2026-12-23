package io.github.sajeyks.greencost.core.ui

import androidx.compose.ui.graphics.Color
import io.github.sajeyks.greencost.core.designsystem.theme.GcColors
import io.github.sajeyks.greencost.core.model.FeeCategory

/** How each fee category is named and coloured everywhere: screens, stories and share cards. */
object CategoryText {
    /** Categories shown in fee breakdowns, in chart-colour order. */
    val charted = listOf(
        FeeCategory.SEND_MONEY,
        FeeCategory.WITHDRAW,
        FeeCategory.PAYBILL,
        FeeCategory.TILL_AND_POCHI,
        FeeCategory.BANK_AND_OTHER,
    )

    fun label(c: FeeCategory): String = when (c) {
        FeeCategory.SEND_MONEY -> "Send money"
        FeeCategory.WITHDRAW -> "Withdraw"
        FeeCategory.PAYBILL -> "Paybill"
        FeeCategory.TILL_AND_POCHI -> "Till & Pochi"
        FeeCategory.BANK_AND_OTHER -> "Bank & other"
        FeeCategory.FULIZA -> "Fuliza"
        FeeCategory.NONE -> "Free"
    }

    /** As a habit: "Sending money", "Agent withdrawals". */
    fun habit(c: FeeCategory): String = when (c) {
        FeeCategory.SEND_MONEY -> "Sending money"
        FeeCategory.WITHDRAW -> "Agent withdrawals"
        FeeCategory.PAYBILL -> "Paying bills"
        FeeCategory.TILL_AND_POCHI -> "Tills & Pochi"
        FeeCategory.BANK_AND_OTHER -> "Bank & other"
        FeeCategory.FULIZA -> "Fuliza"
        FeeCategory.NONE -> "Free transactions"
    }

    /** Legend word: "Send", "Withdraw". */
    fun short(c: FeeCategory): String = when (c) {
        FeeCategory.SEND_MONEY -> "Send"
        FeeCategory.WITHDRAW -> "Withdraw"
        FeeCategory.PAYBILL -> "Paybill"
        FeeCategory.TILL_AND_POCHI -> "Till"
        FeeCategory.BANK_AND_OTHER -> "Other"
        FeeCategory.FULIZA -> "Fuliza"
        FeeCategory.NONE -> "Free"
    }

    /** "1 send", "3 withdrawals". */
    fun count(c: FeeCategory, n: Int): String {
        val (one, many) = when (c) {
            FeeCategory.SEND_MONEY -> "send" to "sends"
            FeeCategory.WITHDRAW -> "withdrawal" to "withdrawals"
            FeeCategory.PAYBILL -> "bill" to "bills"
            FeeCategory.TILL_AND_POCHI -> "till payment" to "till payments"
            FeeCategory.BANK_AND_OTHER -> "other" to "others"
            FeeCategory.FULIZA -> "Fuliza draw" to "Fuliza draws"
            FeeCategory.NONE -> "free one" to "free ones"
        }
        return "${Format.count(n)} ${if (n == 1) one else many}"
    }

    /** Fixed colour per category from the theme's validated categorical set; never by rank. */
    fun color(c: FeeCategory, colors: GcColors): Color {
        val i = charted.indexOf(c)
        return if (i >= 0) colors.chart[i] else colors.text2
    }
}
