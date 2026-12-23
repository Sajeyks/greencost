package io.github.sajeyks.greencost.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** An M-Pesa message no parser understood. Kept so a later parser can read it on rescan. */
@Entity(tableName = "unrecognized_messages")
data class UnrecognizedMessageEntity(
    @PrimaryKey val smsId: Long,
    val body: String,
    val receivedAtEpochMillis: Long,
    val reason: String,
    val parserVersion: Int,
)
