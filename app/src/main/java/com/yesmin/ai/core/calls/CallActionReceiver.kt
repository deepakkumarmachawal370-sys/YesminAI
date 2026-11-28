package com.yesmin.ai.core.calls

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/** Handles the Uthao and Cut karo buttons on the incoming call notification. */
class CallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val controller = CallController(context)
        val message = when (intent.action) {
            CallNotifier.ACTION_ANSWER -> controller.answer()
            CallNotifier.ACTION_REJECT -> controller.reject()
            else -> null
        }
        message?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
        CallNotifier.cancel(context)
    }
}
