package com.melendez.caelum.util.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.melendez.caelum.MainActivity
import com.melendez.caelum.R

/**
 * Keeps the process in the foreground while an assistant reply is being generated, so the system
 * does not kill the app or restrict its network when the student switches away from the chat.
 *
 * The generation itself stays in the ViewModel; this service only holds the foreground state and
 * shows a silent, ongoing notification for as long as a reply is in flight.
 *
 * The service uses the `shortService` type, which fits a short assistant generation and needs no
 * dedicated permission beyond `FOREGROUND_SERVICE`. The system caps a short service at three
 * minutes on Android 14 and later, and the ViewModel stops the service as soon as the reply
 * finishes, so a generation is expected to end well inside that window.
 */
class ChatKeepAliveService : Service() {

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val sessionId = intent?.getLongExtra(EXTRA_SESSION_ID, 0L) ?: 0L
        startForeground(NOTIFICATION_ID, buildNotification(sessionId))
        // The generation is not restarted if the system kills the service
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(sessionId: Long): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (sessionId != 0L) {
                putExtra(ChatNotifier.EXTRA_OPEN_CHAT, true)
                putExtra(ChatNotifier.EXTRA_SESSION_ID, sessionId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            sessionId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentTitle(getString(R.string.prophets))
            .setContentText(getString(R.string.llm_progress_text))
            // Indeterminate progress: the reply streams without a known total length
            .setProgress(0, 0, true)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "prophets_progress"
        const val EXTRA_SESSION_ID = "com.melendez.caelum.extra.KEEP_ALIVE_SESSION_ID"

        private const val NOTIFICATION_ID = 1002

        /** Starts the keep-alive notification for the generation of [sessionId]. */
        fun start(context: Context, sessionId: Long) {
            val intent = Intent(context, ChatKeepAliveService::class.java)
                .putExtra(EXTRA_SESSION_ID, sessionId)
            ContextCompat.startForegroundService(context, intent)
        }

        /** Stops the keep-alive notification; safe to call when it is not running. */
        fun stop(context: Context) {
            context.stopService(Intent(context, ChatKeepAliveService::class.java))
        }

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.llm_progress_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
    }
}
