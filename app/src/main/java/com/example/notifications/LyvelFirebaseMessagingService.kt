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
        val type = data[LyvelNotificationHelper.EXTRA_NOTIFICATION_TYPE].orEmpty().trim()
        val chatId = data[LyvelNotificationHelper.EXTRA_OPEN_CHAT_ID].orEmpty().trim()
        val postId = data[LyvelNotificationHelper.EXTRA_OPEN_POST_ID].orEmpty().trim()
        val userId = data[LyvelNotificationHelper.EXTRA_OPEN_USER_ID].orEmpty().trim()
        val senderId = data[LyvelNotificationHelper.EXTRA_CHAT_SENDER_ID].orEmpty().trim()
        val senderName = data[LyvelNotificationHelper.EXTRA_CHAT_SENDER_NAME]
            ?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.title
            ?: "LYVEL Learn"
        val body = data["body"]
            ?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.body
            ?: ""

        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (!currentUid.isNullOrBlank() && senderId == currentUid) {
            return
        }

        if (chatId.isNotBlank() && (type.isBlank() || type == "CHAT_MESSAGE" || type == "MESSAGE_REACTION")) {
            LyvelNotificationHelper.showChatNotification(
                context = applicationContext,
                chatId = chatId,
                senderId = senderId,
                senderName = senderName,
                messageText = body.ifBlank { "Sent you a message" }
            )
            return
        }

        if (type in setOf("LIKE", "COMMENT", "COMMENT_LIKE", "FOLLOW") || remoteMessage.notification != null) {
            LyvelNotificationHelper.showSocialNotification(
                context = applicationContext,
                type = type.ifBlank { "SOCIAL" },
                title = remoteMessage.notification?.title ?: senderName,
                body = body.ifBlank {
                    when (type) {
                        "LIKE" -> "Liked your post"
                        "COMMENT" -> "Commented on your post"
                        "COMMENT_LIKE" -> "Liked your comment"
                        "FOLLOW" -> "Started following you"
                        else -> "New activity on LYVEL"
                    }
                },
                postId = postId,
                userId = userId.ifBlank { senderId },
                senderId = senderId,
                senderName = senderName
            )
        }
    }
}
