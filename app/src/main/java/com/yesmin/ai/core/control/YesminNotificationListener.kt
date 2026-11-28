package com.yesmin.ai.core.control

import android.service.notification.NotificationListenerService

/**
 * Exists only so Android allows YESMIN to control media playback.
 * It does not read, store, or act on notifications.
 */
class YesminNotificationListener : NotificationListenerService()
