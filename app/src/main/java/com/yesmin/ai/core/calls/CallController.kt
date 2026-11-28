package com.yesmin.ai.core.calls

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.TelecomManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

/**
 * Answers or ends calls using Android's TelecomManager.
 * Needs the ANSWER_PHONE_CALLS permission, which the user grants.
 * YESMIN does not speak into the call and does not record it.
 */
class CallController(private val context: Context) {

    private val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager

    fun hasAnswerPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun answer(): String {
        if (!hasAnswerPermission()) return "Call uthane ki permission nahi hai. Calls screen par permission dein."
        return try {
            telecom.acceptRingingCall()
            "Call utha li."
        } catch (e: SecurityException) {
            "Call uthane ki permission nahi mili."
        }
    }

    fun reject(): String {
        if (!hasAnswerPermission()) return "Call cut karne ki permission nahi hai. Calls screen par permission dein."
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return "Is Android version par app se call cut nahi hoti. Phone se cut karein."
        }
        return endCallApi28()
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private fun endCallApi28(): String =
        try {
            if (telecom.endCall()) "Call cut kar di." else "Call cut nahi ho paayi."
        } catch (e: SecurityException) {
            "Call cut karne ki permission nahi mili."
        }
}

/** Looks up a caller's name in contacts, only if READ_CONTACTS is granted. */
object ContactLookup {

    fun nameFor(context: Context, number: String): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number)
        )
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (e: SecurityException) {
            null
        }
    }
}
