package io.github.sajeyks.greencost.core.sms

import io.github.sajeyks.greencost.core.model.RawMessage
import kotlinx.coroutines.flow.Flow

/** Read access to M-Pesa messages on this phone. */
interface SmsInbox {
    fun hasPermission(): Boolean

    /** How many SMS of any sender are in the inbox (for "we read N messages"). */
    suspend fun countAll(): Int

    /** How many M-Pesa messages arrived after [afterMillis]. */
    suspend fun countMpesa(afterMillis: Long = 0L): Int

    /** M-Pesa messages after [afterMillis], oldest first, in batches. */
    fun readMpesa(afterMillis: Long = 0L, batchSize: Int = 250): Flow<List<RawMessage>>
}
