package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.LyvelFirestoreProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object ActiveChatTracker {
    @Volatile
    var activeChatId: String? = null
}

object LyvelNotificationHelper {
    const val CHANNEL_MESSAGES_ID = "lyvel_messages"
    const val CHANNEL_MESSAGES_NAME = "Direct Messages"
    const val CHANNEL_SOCIAL_ID = "lyvel_social"
    const val CHANNEL_SOCIAL_NAME = "Likes, Comments & Follows"

    const val EXTRA_OPEN_CHAT_ID = "chatId"
    const val EXTRA_OPEN_POST_ID = "postId"
    const val EXTRA_OPEN_USER_ID = "userId"
    const val EXTRA_CHAT_SENDER_ID = "senderId"
    const val EXTRA_CHAT_SENDER_NAME = "senderName"
    const val EXTRA_NOTIFICATION_TYPE = "type"

    private const val PREFS_NOTIF = "lyvel_notif_prefs"
    private const val KEY_PUSH_ENABLED = "push_notifications_enabled"

    fun arePushNotificationsEnabledInPrefs(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_PUSH_ENABLED, true)
    }

    fun setPushNotificationsEnabledInPrefs(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PUSH_ENABLED, enabled)
            .apply()
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val messagesChannel = NotificationChannel(
                CHANNEL_MESSAGES_ID,
                CHANNEL_MESSAGES_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time notifications for new LYVEL direct messages and reactions"
                enableVibration(true)
            }
            val socialChannel = NotificationChannel(
                CHANNEL_SOCIAL_ID,
                CHANNEL_SOCIAL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for likes, comments, comment likes, and new followers"
                enableVibration(true)
            }
            manager.createNotificationChannel(messagesChannel)
            manager.createNotificationChannel(socialChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showChatNotification(
        context: Context,
        chatId: String,
        senderId: String,
        senderName: String,
        messageText: String
    ) {
        if (chatId.isBlank()) return
        if (!arePushNotificationsEnabledInPrefs(context)) return
        if (ActiveChatTracker.activeChatId == chatId) {
            return
        }
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIFICATION_TYPE, "CHAT_MESSAGE")
            putExtra(EXTRA_OPEN_CHAT_ID, chatId)
            putExtra(EXTRA_CHAT_SENDER_ID, senderId)
            putExtra(EXTRA_CHAT_SENDER_NAME, senderName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            chatId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = messageText.ifBlank { "Sent you a message" }
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(senderName.ifBlank { "New Message" })
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(chatId.hashCode(), notification)
        }.onFailure { e ->
            Log.w("LyvelFCM", "Failed to show chat notification: ${e.message}")
        }
    }

    fun showSocialNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        postId: String = "",
        userId: String = "",
        senderId: String = "",
        senderName: String = ""
    ) {
        if (!arePushNotificationsEnabledInPrefs(context)) return
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val notificationKey = "${type}_${postId}_${userId}_${senderId}".hashCode()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIFICATION_TYPE, type)
            if (postId.isNotBlank()) putExtra(EXTRA_OPEN_POST_ID, postId)
            if (userId.isNotBlank()) putExtra(EXTRA_OPEN_USER_ID, userId)
            if (senderId.isNotBlank()) putExtra(EXTRA_CHAT_SENDER_ID, senderId)
            if (senderName.isNotBlank()) putExtra(EXTRA_CHAT_SENDER_NAME, senderName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationKey,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resolvedTitle = title.ifBlank { "LYVEL Learn" }
        val resolvedBody = body.ifBlank { "New activity on your profile" }
        val notification = NotificationCompat.Builder(context, CHANNEL_SOCIAL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(resolvedTitle)
            .setContentText(resolvedBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(resolvedBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationKey, notification)
        }.onFailure { e ->
            Log.w("LyvelFCM", "Failed to show social notification: ${e.message}")
        }
    }

    suspend fun syncCurrentFcmToken(context: Context) = withContext(Dispatchers.IO) {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return@withContext
        runCatching {
            FirebaseMessaging.getInstance().isAutoInitEnabled = true
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                saveFcmTokenForUser(context, uid, token)
            }
        }.onFailure { e ->
            Log.w("LyvelFCM", "Failed to obtain/sync FCM token: ${e.message}")
        }
    }

    suspend fun saveFcmTokenForUser(context: Context, uid: String, token: String) = withContext(Dispatchers.IO) {
        if (uid.isBlank() || token.isBlank()) return@withContext
        val db = LyvelFirestoreProvider.getOnlineDatabase(context.applicationContext)
        val userRef = db.collection("users").document(uid)
        val pushEnabled = arePushNotificationsEnabledInPrefs(context.applicationContext)
        val updateRes = runCatching {
            userRef.update(
                mapOf(
                    "fcmToken" to token,
                    "fcmTokenUpdatedAt" to FieldValue.serverTimestamp(),
                    "notificationsEnabled" to pushEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val err = updateRes.exceptionOrNull()
        if (err is FirebaseFirestoreException && err.code == FirebaseFirestoreException.Code.NOT_FOUND) {
            runCatching {
                val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                val email = authUser?.email.orEmpty()
                val rawUsername = email.substringBefore("@")
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .ifBlank { "user_${uid.take(6)}" }
                    .take(30)
                val displayName = authUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: rawUsername
                val docData = hashMapOf<String, Any>(
                    "id" to uid,
                    "username" to rawUsername,
                    "fullName" to displayName.take(100),
                    "email" to email.take(256),
                    "isVerified" to (authUser?.isEmailVerified == true),
                    "fcmToken" to token,
                    "fcmTokenUpdatedAt" to FieldValue.serverTimestamp(),
                    "notificationsEnabled" to pushEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(docData).await()
            }.onFailure { createErr ->
                Log.w("LyvelFCM", "Failed to create user doc for FCM token: ${createErr.message}")
            }
        } else if (err != null) {
            Log.w("LyvelFCM", "Failed to save FCM token to Firestore: ${err.message}")
        }
    }

    suspend fun clearFcmTokenBeforeLogout(context: Context) = withContext(Dispatchers.IO) {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (!uid.isNullOrBlank()) {
            runCatching {
                val db = LyvelFirestoreProvider.getOnlineDatabase(context.applicationContext)
                db.collection("users").document(uid)
                    .update(
                        mapOf(
                            "fcmToken" to FieldValue.delete(),
                            "fcmTokenUpdatedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }.onFailure { e ->
                Log.w("LyvelFCM", "Failed to remove FCM token from Firestore on logout: ${e.message}")
            }
        }
        runCatching {
            FirebaseMessaging.getInstance().deleteToken().await()
        }.onFailure { e ->
            Log.w("LyvelFCM", "Failed to delete local FCM registration token: ${e.message}")
        }
    }
}
