package com.melendez.caelum.util

import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeCountKtTest {

    @Test
    fun `no unread conversations leaves the badge empty`() {
        assertEquals("", unreadBadgeText(0))
        assertEquals("", unreadBadgeText(-1))
    }

    @Test
    fun `a small count is shown as it is`() {
        assertEquals("1", unreadBadgeText(1))
        assertEquals("9", unreadBadgeText(9))
        assertEquals("99", unreadBadgeText(99))
    }

    @Test
    fun `a large count is capped`() {
        assertEquals("99+", unreadBadgeText(100))
        assertEquals("99+", unreadBadgeText(1_234))
    }
}
