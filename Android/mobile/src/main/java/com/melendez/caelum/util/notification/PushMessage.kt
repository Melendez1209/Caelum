package com.melendez.caelum.util.notification

import androidx.annotation.StringRes
import com.melendez.caelum.R
import com.melendez.caelum.util.llm.LlmStrings

/** What a push asks the app to do once the student taps it */
internal enum class PushKind {
    /** An exam reminder or a new mark, opened on the matching exam detail screen */
    EXAM,

    /** A broadcast announcement, opened on the home screen */
    ANNOUNCEMENT,

    /** Anything the sender did not classify */
    GENERIC
}

/**
 * A push after the data payload and the notification payload have been merged. Both halves are
 * optional because the Firebase console only sends a notification payload, while a server can send
 * data only.
 */
internal data class PushMessage(
    val title: String?,
    val body: String,
    val kind: PushKind,
    val examId: Long? = null,
    val sessionId: Long? = null,
    val tag: String? = null,
) {
    /** The sender's title, or the app's own wording when the push carried none */
    fun resolveTitle(strings: LlmStrings): String =
        title?.takeIf { it.isNotBlank() } ?: strings.get(kind.fallbackTitleRes())
}

@StringRes
internal fun PushKind.fallbackTitleRes(): Int = when (this) {
    PushKind.EXAM -> R.string.push_title_exam
    PushKind.ANNOUNCEMENT -> R.string.push_title_announcement
    PushKind.GENERIC -> R.string.push_title_generic
}

/**
 * Data keys a sender may set. The Firebase console cannot fill these in, so exam deep links need a
 * server or the REST API; see Android/PUSH_NOTIFICATIONS.md for the full contract.
 */
internal object PushKeys {
    const val TYPE = "type"
    const val TITLE = "title"
    const val BODY = "body"
    const val EXAM_ID = "exam_id"
    const val SESSION_ID = "session_id"
    const val TAG = "tag"

    const val TYPE_EXAM = "exam"
    const val TYPE_ANNOUNCEMENT = "announcement"
}

/**
 * Merges a received message into a [PushMessage], or null when the sender supplied neither a body
 * nor a usable data payload. Data values win over the notification payload so a server can localise
 * or override the wording the console would otherwise show.
 */
internal fun parsePushMessage(
    data: Map<String, String>,
    notificationTitle: String?,
    notificationBody: String?,
): PushMessage? {
    val body = data[PushKeys.BODY]?.trim()?.takeIf { it.isNotEmpty() }
        ?: notificationBody?.trim()?.takeIf { it.isNotEmpty() }
        ?: return null

    val title = data[PushKeys.TITLE]?.trim()?.takeIf { it.isNotEmpty() }
        ?: notificationTitle?.trim()?.takeIf { it.isNotEmpty() }

    val kind = when (data[PushKeys.TYPE]?.trim()?.lowercase()) {
        PushKeys.TYPE_EXAM -> PushKind.EXAM
        PushKeys.TYPE_ANNOUNCEMENT -> PushKind.ANNOUNCEMENT
        else -> PushKind.GENERIC
    }

    return PushMessage(
        title = title,
        body = body,
        kind = kind,
        examId = data[PushKeys.EXAM_ID]?.trim()?.toLongOrNull()?.takeIf { it > 0L },
        sessionId = data[PushKeys.SESSION_ID]?.trim()?.toLongOrNull()?.takeIf { it > 0L },
        tag = data[PushKeys.TAG]?.trim()?.takeIf { it.isNotEmpty() },
    )
}
