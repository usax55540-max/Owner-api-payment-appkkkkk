package com.gatewayx.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

// Naya SMS aate hi: bank SMS ko queue me daalo aur sync chalao
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val store = Store(context)
        if (store.bank.isNullOrBlank()) return

        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val body = msgs.joinToString("") { it.messageBody ?: "" }
        val low = body.lowercase()
        if (!(low.contains("debited") || low.contains("credited"))) return

        store.enqueue(body)
        SyncWorker.enqueue(context)
    }
}
