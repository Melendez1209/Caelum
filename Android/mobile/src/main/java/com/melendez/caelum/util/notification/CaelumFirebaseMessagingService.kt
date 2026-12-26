package com.melendez.caelum.util.notification

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives Firebase Cloud Messaging pushes.
 *
 * Notification-only messages delivered while the app is in the background are shown by the Firebase
 * SDK itself, using the channel named in the manifest, which is why [PushNotifier.ensureChannel] runs
 * at app start. Foreground messages, and every data message, arrive here.
 */
class CaelumFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val message = parsePushMessage(
            data = remoteMessage.data,
            notificationTitle = remoteMessage.notification?.title,
            notificationBody = remoteMessage.notification?.body
        )
        if (message == null) {
            Log.d(TAG, "Push carried no displayable content")
            return
        }
        if (!PushPreferences.isEnabled(this)) {
            Log.d(TAG, "Push ignored because notifications are switched off")
            return
        }
        PushNotifier.show(this, message)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onNewToken(token: String) {
        // Legacy callback, still sent on a token refresh while the new registration mode is off
        Log.d(TAG, "Refreshed push token")
        PushPreferences.saveToken(this, token)
    }

    override fun onRegistered(token: String) {
        Log.d(TAG, "Push token: $token")
        PushPreferences.saveToken(this, token)
    }

    override fun onUnregistered(token: String) {
        PushPreferences.clearToken(this)
    }

    private companion object {
        const val TAG = "CaelumPush"
    }
}
