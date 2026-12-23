package io.github.sajeyks.greencost.core.model

/** What an M-Pesa message describes. */
enum class TransactionKind(
    /** Counts toward "money moved out", the base of fee per KSh 1,000. */
    val movesMoneyOut: Boolean,
    val category: FeeCategory,
    /** Kinds that share a receipt code with another message get their own key group. */
    internal val keyGroup: String = "TX",
) {
    SEND_MONEY(true, FeeCategory.SEND_MONEY),
    POCHI(true, FeeCategory.TILL_AND_POCHI),
    BUY_GOODS(true, FeeCategory.TILL_AND_POCHI),
    PAYBILL(true, FeeCategory.PAYBILL),
    WITHDRAW(true, FeeCategory.WITHDRAW),
    AIRTIME(true, FeeCategory.BANK_AND_OTHER),
    SAVINGS_IN(false, FeeCategory.BANK_AND_OTHER),
    SAVINGS_OUT(false, FeeCategory.BANK_AND_OTHER),
    DEPOSIT(false, FeeCategory.NONE),
    RECEIVED(false, FeeCategory.NONE),
    REVERSAL(false, FeeCategory.NONE, keyGroup = "RV"),
    FULIZA_DRAW(false, FeeCategory.FULIZA, keyGroup = "FZ"),
    FULIZA_REPAY(false, FeeCategory.FULIZA, keyGroup = "FR"),
}

/** The groups the app reports fees in. Fuliza is its own, never mixed into transaction fees. */
enum class FeeCategory {
    SEND_MONEY,
    WITHDRAW,
    PAYBILL,
    TILL_AND_POCHI,
    BANK_AND_OTHER,
    FULIZA,
    NONE,
}

/** Where a record came from. A transaction can be confirmed by both. */
enum class DataSource(val bit: Int) {
    SMS(1),
    PDF(2);

    companion object {
        fun fromBits(bits: Int): Set<DataSource> = entries.filterTo(mutableSetOf()) { bits and it.bit != 0 }
        fun toBits(sources: Set<DataSource>): Int = sources.fold(0) { acc, s -> acc or s.bit }
    }
}
