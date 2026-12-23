package io.github.sajeyks.greencost.core.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/**
 * Live tracking: when an SMS from MPESA arrives, queue a short incremental read. The message
 * itself is not handled here; the worker reads it from the inbox like every other one, so there
 * is exactly one path into the store.
 */
class SmsArrivedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val fromMpesa = Telephony.Sms.Intents.getMessagesFromIntent(intent).orEmpty().any { sms ->
            sms.originatingAddress.orEmpty().filter(Char::isLetter).equals("MPESA", ignoreCase = true)
        }
        if (fromMpesa) SyncScheduler.readNewMessages(context)
    }
}
