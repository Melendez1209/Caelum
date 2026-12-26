package com.melendez.caelum.util.notification

import com.melendez.caelum.R
import com.melendez.caelum.util.llm.FakeStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class PushMessageTest {

    private val strings = FakeStrings().apply {
        put(R.string.push_title_exam, "exam fallback")
        put(R.string.push_title_announcement, "announcement fallback")
        put(R.string.push_title_generic, "generic fallback")
    }

    @Test
    fun `data payload carries the exam deep link`() {
        val message = parsePushMessage(
            data = mapOf(
                PushKeys.TYPE to PushKeys.TYPE_EXAM,
                PushKeys.TITLE to "Mock exam tomorrow",
                PushKeys.BODY to "You have an exam on Friday",
                PushKeys.EXAM_ID to "42",
                PushKeys.TAG to "exam-42",
            ),
            notificationTitle = null,
            notificationBody = null
        )

        assertEquals(PushKind.EXAM, message?.kind)
        assertEquals("Mock exam tomorrow", message?.title)
        assertEquals("You have an exam on Friday", message?.body)
        assertEquals(42L, message?.examId)
        assertEquals("exam-42", message?.tag)
    }

    @Test
    fun `console message without data uses the notification payload`() {
        val message = parsePushMessage(
            data = emptyMap(),
            notificationTitle = "Welcome",
            notificationBody = "Thanks for installing Caelum"
        )

        assertEquals(PushKind.GENERIC, message?.kind)
        assertEquals("Welcome", message?.title)
        assertEquals("Thanks for installing Caelum", message?.body)
    }

    @Test
    fun `data title wins over the notification title`() {
        val message = parsePushMessage(
            data = mapOf(PushKeys.TITLE to "Data title"),
            notificationTitle = "Notification title",
            notificationBody = "Body"
        )

        assertEquals("Data title", message?.title)
    }

    @Test
    fun `message without any body is dropped`() {
        val message = parsePushMessage(
            data = mapOf(PushKeys.TYPE to PushKeys.TYPE_EXAM, PushKeys.EXAM_ID to "7"),
            notificationTitle = "No body here",
            notificationBody = "   "
        )

        assertNull(message)
    }

    @Test
    fun `invalid exam id is ignored`() {
        val message = parsePushMessage(
            data = mapOf(
                PushKeys.TYPE to PushKeys.TYPE_EXAM,
                PushKeys.BODY to "Body",
                PushKeys.EXAM_ID to "not-a-number"
            ),
            notificationTitle = null,
            notificationBody = null
        )

        assertEquals(PushKind.EXAM, message?.kind)
        assertNull(message?.examId)
    }

    @Test
    fun `exam type is matched case insensitively`() {
        val message = parsePushMessage(
            data = mapOf(PushKeys.TYPE to "EXAM", PushKeys.BODY to "Body"),
            notificationTitle = null,
            notificationBody = null
        )

        assertEquals(PushKind.EXAM, message?.kind)
    }

    @Test
    fun `title falls back to the app wording per kind`() {
        val exam = parsePushMessage(
            data = mapOf(PushKeys.TYPE to PushKeys.TYPE_EXAM, PushKeys.BODY to "Body"),
            notificationTitle = null,
            notificationBody = null
        )
        val announcement = parsePushMessage(
            data = mapOf(PushKeys.TYPE to PushKeys.TYPE_ANNOUNCEMENT, PushKeys.BODY to "Body"),
            notificationTitle = null,
            notificationBody = null
        )
        val generic = parsePushMessage(
            data = mapOf(PushKeys.BODY to "Body"),
            notificationTitle = null,
            notificationBody = null
        )

        assertEquals("exam fallback", exam?.resolveTitle(strings))
        assertEquals("announcement fallback", announcement?.resolveTitle(strings))
        assertEquals("generic fallback", generic?.resolveTitle(strings))
    }

    @Test
    fun `data payload carries the session deep link`() {
        val message = parsePushMessage(
            data = mapOf(
                PushKeys.TYPE to PushKeys.TYPE_EXAM,
                PushKeys.BODY to "Pick up where you left off",
                PushKeys.SESSION_ID to "9"
            ),
            notificationTitle = null,
            notificationBody = null
        )

        assertEquals(9L, message?.sessionId)
    }

    @Test
    fun `notification id is stable and distinct per exam`() {
        fun message(examId: Long) = PushMessage(
            title = null,
            body = "Body",
            kind = PushKind.EXAM,
            examId = examId
        )

        assertEquals(
            PushNotifier.notificationId(message(11)),
            PushNotifier.notificationId(message(11))
        )
        assertFalse(
            PushNotifier.notificationId(message(11)) == PushNotifier.notificationId(message(12))
        )
    }
}
