package com.resilient.oneuicompanion.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NowBarItem(
    val key: String,
    val packageName: String,
    val title: String,
    val subtitle: String,
    val isMedia: Boolean = false
)

class NowBarNotificationService : NotificationListenerService() {

    companion object {
        private val _activities = MutableStateFlow<List<NowBarItem>>(emptyList())
        val activities: StateFlow<List<NowBarItem>> = _activities.asStateFlow()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshAll()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshAll()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshAll()
    }

    private fun refreshAll() {
        val list = runCatching { activeNotifications }.getOrNull().orEmpty()
            .asSequence()
            .filter { it.packageName != packageName }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras ?: return@mapNotNull null
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                if (title.isBlank() && text.isBlank()) return@mapNotNull null
                val isMedia = sbn.notification.category == Notification.CATEGORY_TRANSPORT ||
                    extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
                NowBarItem(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    title = title.ifBlank { sbn.packageName },
                    subtitle = text,
                    isMedia = isMedia
                )
            }
            .sortedByDescending { it.isMedia }
            .take(5)
            .toList()
        _activities.value = list
    }
}
