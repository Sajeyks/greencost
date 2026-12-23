package io.github.sajeyks.greencost.core.model

import java.time.Instant

/** An M-Pesa message that looks like a transaction but matched no known format. */
data class UnknownMessage(
    val smsId: Long,
    val body: String,
    val receivedAt: Instant,
    val status: Status,
    val label: MessageLabel?,
) {
    enum class Status {
        /** Waiting for the user to say what it is. */
        NEW,

        /** Sent to the developers; stays unread until a parser update understands it. */
        REPORTED,

        /** The user said it is not a transaction. Hidden. */
        DISMISSED,
    }
}

/** The user's one-tap answer to "What is this?". */
enum class MessageLabel(val title: String) {
    SENT("Sent money"),
    PAID("Paid a till or paybill"),
    WITHDREW("Withdrew cash"),
    RECEIVED("Received money"),
    AIRTIME("Airtime or bundles"),
    FULIZA("Fuliza"),
    SAVINGS_OR_LOAN("Savings or loan"),
    OTHER("Something else"),
    NOT_A_TRANSACTION("Not a transaction"),
}
