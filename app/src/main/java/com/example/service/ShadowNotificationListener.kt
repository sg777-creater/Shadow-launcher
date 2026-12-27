package com.example.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.audio.SystemSfxCue
import com.example.audio.SystemSoundEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ShadowNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        SystemSoundEngine.init(applicationContext)
        refreshActiveCounts()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshActiveCounts()
        if (sbn != null && !sbn.isOngoing && sbn.packageName != packageName) {
            SystemSoundEngine.playCue(SystemSfxCue.NOTIFICATION_PULSE)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActiveCounts()
    }

    private fun refreshActiveCounts() {
        runCatching {
            val active = activeNotifications ?: return
            val counts = mutableMapOf<String, Int>()
            for (sbn in active) {
                if (sbn.isOngoing) continue
                counts[sbn.packageName] = (counts[sbn.packageName] ?: 0) + 1
            }
            _badgeCounts.value = counts
        }
    }

    companion object {
        private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()
    }
}
