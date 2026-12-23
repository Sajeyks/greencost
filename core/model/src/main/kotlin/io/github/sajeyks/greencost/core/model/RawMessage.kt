package io.github.sajeyks.greencost.core.model

import java.time.Instant

/** An SMS as read from the phone, before parsing. */
data class RawMessage(
    val id: Long,
    val sender: String,
    val body: String,
    val receivedAt: Instant,
)
