package com.yesmin.ai.core.control

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.core.app.NotificationManagerCompat

/**
 * Controls media apps (YouTube, music players) through the system media session.
 * Needs Notification access, which the user turns on in Settings.
 * YESMIN does not read or store notifications.
 */
class MediaControl(private val context: Context) {

    fun hasNotificationAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun perform(action: MediaCommand): String {
        if (!hasNotificationAccess()) {
            return "Media control ke liye Notification access on karein. App Control screen par jaayein."
        }
        val controller = activeController() ?: return "Abhi koi media app chal nahi rahi."
        val transport = controller.transportControls
        return when (action) {
            MediaCommand.PLAY -> {
                transport.play()
                "Play kar diya."
            }
            MediaCommand.PAUSE -> {
                transport.pause()
                "Pause kar diya."
            }
            MediaCommand.NEXT -> {
                transport.skipToNext()
                "Agla gana ya video chala diya."
            }
            MediaCommand.PREVIOUS -> {
                transport.skipToPrevious()
                "Pichla gana ya video chala diya."
            }
        }
    }

    /** Adjusts media volume. Reports the real level after the change. */
    fun adjustVolume(up: Boolean): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val word = if (up) "badha" else "kam"
        return "Volume $word kiya. Abhi $current/$max."
    }

    private fun activeController(): MediaController? {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val listener = ComponentName(context, YesminNotificationListener::class.java)
        val sessions = try {
            manager.getActiveSessions(listener)
        } catch (e: SecurityException) {
            return null
        }
        return sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
    }
}
