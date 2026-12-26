package com.melendez.caelum.util.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.melendez.caelum.MainActivity
import com.melendez.caelum.R
import com.melendez.caelum.util.llm.AndroidLlmStrings

/**
 * Posts the notifications carried by Firebase Cloud Messaging pushes. The channel is created on
 * app start so a notification delivered while the app is in the background is not dropped by the
 * system for pointing at an unknown channel.
 */
object PushNotifier {

    /** Extras read by [MainActivity] when the student taps an exam reminder */
    const val EXTRA_OPEN_EXAM = "com.melendez.caelum.extra.OPEN_EXAM"
    const val EXTRA_EXAM_ID = "com.melendez.caelum.extra.EXAM_ID"

    /**
     * Topic every broadcast push is sent to. A device unsubscribes from it when the student turns
     * push notifications off, which is the only way to stop notification-only messages: those are
     * displayed by the Firebase SDK before the app sees them.
     */
    const val TOPIC_UPDATES = "caelum_updates"

    private const val BASE_NOTIFICATION_ID = 2000

    /** Creates the channel once; calling it again is a no-op */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            context.getString(R.string.push_channel_id),
            context.getString(R.string.push_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.push_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    internal fun show(context: Context, message: PushMessage) {
        ensureChannel(context)

        val strings = AndroidLlmStrings(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            when {
                // A session deep link takes precedence, so one push cannot open two screens
                message.sessionId != null -> {
                    putExtra(ChatNotifier.EXTRA_OPEN_CHAT, true)
                    putExtra(ChatNotifier.EXTRA_SESSION_ID, message.sessionId)
                }

                message.kind == PushKind.EXAM && message.examId != null -> {
                    putExtra(EXTRA_OPEN_EXAM, true)
                    putExtra(EXTRA_EXAM_ID, message.examId)
                }
            }
        }
        val id = notificationId(message)
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification =
            NotificationCompat.Builder(context, context.getString(R.string.push_channel_id))
                .setSmallIcon(R.mipmap.ic_launcher_foreground)
                .setContentTitle(message.resolveTitle(strings))
                .setContentText(message.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

        context.getSystemService(NotificationManager::class.java)?.notify(id, notification)
    }

    /** Stable per push, so a corrected reminder replaces the previous one instead of stacking */
    internal fun notificationId(message: PushMessage): Int {
        message.tag?.let { return BASE_NOTIFICATION_ID + (it.hashCode() and 0xFFF) }
        message.examId?.let { return BASE_NOTIFICATION_ID + 100 + (it % 500).toInt() }
        return BASE_NOTIFICATION_ID + 1
    }
}

/** Subscribes or unsubscribes the device from the broadcast topic, ignoring a missing Firebase app */
internal object PushTopics {

    fun apply(enabled: Boolean) {
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull() ?: return
        val task = if (enabled) {
            messaging.subscribeToTopic(PushNotifier.TOPIC_UPDATES)
        } else {
            messaging.unsubscribeFromTopic(PushNotifier.TOPIC_UPDATES)
        }
        task.addOnCompleteListener { completed ->
            if (!completed.isSuccessful) {
                Log.w("CaelumPush", "Failed to update push topic", completed.exception)
            }
        }
    }
}
