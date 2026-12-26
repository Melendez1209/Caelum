package com.melendez.caelum.util

/**
 * The number shown on the unread badge, capped so a large count cannot widen its navigation bar
 * item. A count of zero means there is nothing to show.
 */
fun unreadBadgeText(count: Int): String = when {
    count <= 0 -> ""
    count > 99 -> "99+"
    else -> count.toString()
}
