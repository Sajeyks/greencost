package io.github.sajeyks.greencost.core.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sajeyks.greencost.core.model.RawMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class AndroidSmsInbox @Inject constructor(
    @ApplicationContext private val context: Context,
) : SmsInbox {

    override fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    override suspend fun countAll(): Int = count(selection = null, args = null)

    override suspend fun countMpesa(afterMillis: Long): Int =
        count(MPESA_SELECTION, arrayOf(afterMillis.toString()))

    override fun readMpesa(afterMillis: Long, batchSize: Int): Flow<List<RawMessage>> = flow {
        if (!hasPermission()) return@flow
        val cursor = context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            MPESA_SELECTION,
            arrayOf(afterMillis.toString()),
            "${Telephony.Sms.DATE} ASC",
        ) ?: return@flow
        cursor.use { c ->
            val id = c.getColumnIndexOrThrow(Telephony.Sms._ID)
            val address = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val body = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val date = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
            val batch = ArrayList<RawMessage>(batchSize)
            while (c.moveToNext()) {
                batch += RawMessage(
                    id = c.getLong(id),
                    sender = c.getString(address).orEmpty(),
                    body = c.getString(body).orEmpty(),
                    receivedAt = Instant.ofEpochMilli(c.getLong(date)),
                )
                if (batch.size == batchSize) {
                    emit(batch.toList())
                    batch.clear()
                }
            }
            if (batch.isNotEmpty()) emit(batch.toList())
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun count(selection: String?, args: Array<String>?): Int = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext 0
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI, arrayOf(Telephony.Sms._ID), selection, args, null,
        )?.use { it.count } ?: 0
    }

    private companion object {
        /** "MPESA" or "M-PESA", any case. The parser double-checks the sender. */
        const val MPESA_SELECTION =
            "UPPER(REPLACE(${Telephony.Sms.ADDRESS}, '-', '')) = 'MPESA' AND ${Telephony.Sms.DATE} > ?"
    }
}
