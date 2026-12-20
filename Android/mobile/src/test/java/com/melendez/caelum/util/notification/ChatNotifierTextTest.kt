package com.melendez.caelum.util.notification

import com.melendez.caelum.R
import com.melendez.caelum.util.llm.FakeStrings
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatNotifierTextTest {

    private val strings = FakeStrings().apply {
        put(R.string.llm_notification_reply_ready, "ready")
        put(R.string.llm_notification_stopped, "stopped")
        put(R.string.llm_notification_failed, "failed")
    }

    @Test
    fun `first line of the reply is used as the preview`() {
        val text = replyNotificationText(
            content = "Here is your analysis\nwith more detail",
            success = true,
            cancelled = false,
            strings = strings
        )

        assertEquals("Here is your analysis", text)
    }

    @Test
    fun `leading blank lines are skipped`() {
        val text = replyNotificationText(
            content = "\n\n  Actual answer  \nrest",
            success = true,
            cancelled = false,
            strings = strings
        )

        assertEquals("Actual answer", text)
    }

    @Test
    fun `long first line is truncated`() {
        val text = replyNotificationText(
            content = "x".repeat(200),
            success = true,
            cancelled = false,
            strings = strings
        )

        assertEquals(80, text.length)
    }

    @Test
    fun `empty successful reply falls back to the ready string`() {
        val text = replyNotificationText(
            content = "",
            success = true,
            cancelled = false,
            strings = strings
        )

        assertEquals("ready", text)
    }

    @Test
    fun `cancelled reply falls back to the stopped string`() {
        val text = replyNotificationText(
            content = "",
            success = false,
            cancelled = true,
            strings = strings
        )

        assertEquals("stopped", text)
    }

    @Test
    fun `failed reply falls back to the failed string`() {
        val text = replyNotificationText(
            content = "",
            success = false,
            cancelled = false,
            strings = strings
        )

        assertEquals("failed", text)
    }
}
