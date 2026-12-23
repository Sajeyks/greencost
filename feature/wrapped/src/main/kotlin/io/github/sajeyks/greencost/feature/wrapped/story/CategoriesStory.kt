package io.github.sajeyks.greencost.feature.wrapped.story

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import io.github.sajeyks.greencost.core.ui.CategoryText
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.feature.wrapped.StoryStyle

/** Story 3: where the fees came from. */
@Composable
internal fun ColumnScope.CategoriesStory(r: WrappedReport, s: StoryStyle) {
    val top = r.categories.firstOrNull() ?: return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Lead(
            when {
                r.categories.size == 1 -> "All your fees came from one habit:"
                top.share >= 0.5 -> "Most of your fees came from one habit:"
                top.share >= 0.4 -> "Almost half your fees came from one habit:"
                else -> "Your biggest fee habit:"
            },
            s.text,
        )
        BigText(CategoryText.habit(top.category), s.text, maxSize = 52.sp, maxLines = 2)
    }
    val max = top.fees.cents.toFloat()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        r.categories.take(5).forEachIndexed { i, c ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Text(CategoryText.habit(c.category), style = bodyStyle.copy(fontWeight = FontWeight.SemiBold), color = s.text, modifier = Modifier.weight(1f))
                    Text(Format.ksh(c.fees), style = monoStyle.copy(fontSize = 15.sp), color = s.text)
                }
                Bar(c.fees.cents / max, s.text, s.text.copy(alpha = 0.1f))
                Text(
                    "${Format.percent(c.share)}${if (i == 0) " of fees" else ""} · ${CategoryText.count(c.category, c.count)}",
                    style = smallStyle.copy(fontSize = 12.sp),
                    color = s.text2,
                )
            }
        }
    }
    r.priciestFee?.let { tx ->
        Panel(s) {
            Text("YOUR PRICIEST SINGLE FEE", style = eyebrowStyle, color = s.text2)
            Text(bold("**${Format.ksh(tx.feeOrZero)}** ${whatFor(tx)} on ${Format.date(tx.occurredAt.toLocalDate())}."), style = bodyStyle, color = s.text)
        }
    }
}

/** "to withdraw KSh 50,000 at an agent". Never names the other person. */
internal fun whatFor(tx: Transaction): String {
    val amount = Format.ksh(tx.amount)
    return when (tx.kind) {
        TransactionKind.SEND_MONEY -> "to send $amount"
        TransactionKind.POCHI -> "to pay $amount to a Pochi"
        TransactionKind.BUY_GOODS -> "to pay $amount at a till"
        TransactionKind.PAYBILL -> "to pay a bill of $amount"
        TransactionKind.WITHDRAW -> "to withdraw $amount at an agent"
        TransactionKind.AIRTIME -> "on $amount of airtime"
        else -> if (tx.kind.category == FeeCategory.BANK_AND_OTHER) "on a $amount transfer" else "on $amount"
    }
}
