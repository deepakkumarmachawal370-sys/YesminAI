package com.yesmin.ai.core.calls

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager

/**
 * Listens to phone state changes. It only reacts to RINGING, OFFHOOK and IDLE.
 * It does not record anything.
 */
class CallStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                // The number may be null on Android 9+ without READ_CALL_LOG.
                val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                    ?.takeIf { it.isNotBlank() }
                val caller = number?.let { ContactLookup.nameFor(context, it) }
                    ?: number
                    ?: "Unknown caller"
                CallNotifier.showIncoming(context, caller)
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK,
            TelephonyManager.EXTRA_STATE_IDLE -> CallNotifier.cancel(context)
        }
    }
}
