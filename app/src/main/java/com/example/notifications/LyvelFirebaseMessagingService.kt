package com.example.notifications

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LyvelFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("LyvelFCM", "Refreshed FCM token")
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (!uid.isNullOrBlank()) {
            serviceScope.launch {
                LyvelNotificationHelper.saveFcmTokenForUser(applicationContext, uid, token)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        val chatId = data[LyvelNotificationHelper.EXTRA_OPEN_CHAT_ID].orEmpty()
        val senderId = data[LyvelNotificationHelper.EXTRA_CHAT_SENDER_ID].orEmpty()
        val senderName = data[LyvelNotificationHelper.EXTRA_CHAT_SENDER_NAME]
            ?: remoteMessage.notification?.title
            ?: "New Message"
        val body = data["body"]
            ?: remoteMessage.notification?.body
            ?: "Sent you a message"

        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (!currentUid.isNullOrBlank() && senderId == currentUid) {
            return
        }

        if (chatId.isNotBlank()) {
            LyvelNotificationHelper.showChatNotification(
                context = applicationContext,
                chatId = chatId,
                senderId = senderId,
                senderName = senderName,
                messageText = body
            )
        }
    }
}
