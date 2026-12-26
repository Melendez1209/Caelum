package com.melendez.caelum.util.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.melendez.caelum.MainActivity
import com.melendez.caelum.R
import com.melendez.caelum.util.llm.LlmStrings

/**
 * Posts the local notification shown when an assistant reply finishes or is interrupted while the
 * student is away from the chat screen. Tapping it reopens the app on the conversation that
 * produced the reply.
 */
object ChatNotifier {

    const val CHANNEL_ID = "prophets_replies"
    const val EXTRA_OPEN_CHAT = "com.melendez.caelum.extra.OPEN_CHAT"
    const val EXTRA_SESSION_ID = "com.melendez.caelum.extra.SESSION_ID"

    /** A single slot, so the newest reply replaces the previous notification. */
    private const val NOTIFICATION_ID = 1001

    /** Creates the channel once; calling it again is a no-op. */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.llm_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, sessionId: Long, title: String, text: String) {
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_OPEN_CHAT, true)
            putExtra(EXTRA_SESSION_ID, sessionId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            sessionId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        context.getSystemService(NotificationManager::class.java)
            ?.notify(NOTIFICATION_ID, notification)
    }
}

/**
 * Picks the notification body: the first line of the reply when there is one, otherwise a short
 * status for the way the reply ended. Kept separate from [ChatNotifier] so it can be unit tested.
 */
internal fun replyNotificationText(
    content: String,
    success: Boolean,
    cancelled: Boolean,
    strings: LlmStrings
): String {
    val preview = content.lineSequence()
        .firstOrNull { it.isNotBlank() }
        ?.trim()
        ?.take(80)
    if (!preview.isNullOrEmpty()) return preview

    val resource = when {
        success -> R.string.llm_notification_reply_ready
        cancelled -> R.string.llm_notification_stopped
        else -> R.string.llm_notification_failed
    }
    return strings.get(resource)
}
