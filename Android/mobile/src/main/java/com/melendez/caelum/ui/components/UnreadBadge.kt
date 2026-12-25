package com.melendez.caelum.ui.components

import androidx.compose.material3.Badge
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.melendez.caelum.R
import com.melendez.caelum.util.unreadBadgeText

/**
 * The number of conversations holding a reply that finished while they were not on screen. Renders
 * nothing when there is nothing to read, and describes the count for screen readers rather than
 * letting them read the bare number.
 */
@Composable
fun UnreadBadge(count: Int) {
    if (count <= 0) return
    val label = pluralStringResource(R.plurals.llm_unread_sessions, count, count)
    Badge(modifier = Modifier.clearAndSetSemantics { contentDescription = label }) {
        Text(text = unreadBadgeText(count))
    }
}
