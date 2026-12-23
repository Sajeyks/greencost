package io.github.sajeyks.greencost.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.sajeyks.greencost.core.model.MessageLabel
import io.github.sajeyks.greencost.core.model.UnknownMessage
import java.time.Instant

/** An M-Pesa message no parser understood. Kept so the user can see it and help us learn the format. */
@Entity(tableName = "unrecognized_messages")
data class UnrecognizedMessageEntity(
    @PrimaryKey val smsId: Long,
    val body: String,
    val receivedAtEpochMillis: Long,
    val reason: String,
    val parserVersion: Int,
    @ColumnInfo(defaultValue = "NEW") val status: String = UnknownMessage.Status.NEW.name,
    val label: String? = null,
)

fun UnrecognizedMessageEntity.toModel() = UnknownMessage(
    smsId = smsId,
    body = body,
    receivedAt = Instant.ofEpochMilli(receivedAtEpochMillis),
    status = runCatching { UnknownMessage.Status.valueOf(status) }.getOrDefault(UnknownMessage.Status.NEW),
    label = label?.let { runCatching { MessageLabel.valueOf(it) }.getOrNull() },
)
