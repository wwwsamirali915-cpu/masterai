package com.example.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CapturedNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long
)

class MasterNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActiveNotifications()
    }

    private fun refreshActiveNotifications() {
        try {
            val items = activeNotifications
                ?.filter { it.packageName != packageName }
                ?.mapNotNull { sbn ->
                    val extras = sbn.notification?.extras ?: return@mapNotNull null
                    val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
                    val text = extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()
                    if (title.isBlank() && text.isBlank()) return@mapNotNull null
                    CapturedNotification(
                        packageName = sbn.packageName,
                        title = title.ifBlank { sbn.packageName },
                        text = text,
                        postTime = sbn.postTime
                    )
                }
                ?.sortedByDescending { it.postTime }
                ?.take(12)
                .orEmpty()
            _notifications.value = items
        } catch (_: Exception) {
        }
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _notifications = MutableStateFlow<List<CapturedNotification>>(emptyList())
        val notifications: StateFlow<List<CapturedNotification>> = _notifications.asStateFlow()
    }
}
