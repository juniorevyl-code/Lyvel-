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
    const val EXTRA_OPEN_CHAT_ID = "chatId"
    const val EXTRA_CHAT_SENDER_ID = "senderId"
    const val EXTRA_CHAT_SENDER_NAME = "senderName"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_MESSAGES_ID,
                CHANNEL_MESSAGES_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time notifications for new LYVEL direct messages"
                enableVibration(true)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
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
        if (ActiveChatTracker.activeChatId == chatId) {
            // Do not display noisy heads-up banner if user is already reading this exact chat
            return
        }
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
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

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(senderName.ifBlank { "New Message" })
            .setContentText(messageText.ifBlank { "Sent you a message" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(messageText.ifBlank { "Sent you a message" }))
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

    suspend fun syncCurrentFcmToken(context: Context) = withContext(Dispatchers.IO) {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return@withContext
        runCatching {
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
        runCatching {
            val db = LyvelFirestoreProvider.getOnlineDatabase(context.applicationContext)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "fcmToken" to token,
                        "fcmTokenUpdatedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }.onFailure { e ->
            Log.w("LyvelFCM", "Failed to save FCM token to Firestore: ${e.message}")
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
