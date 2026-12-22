package com.melendez.caelum.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.MarkdownTypography

/**
 * Markdown typography for in-app surfaces. The library default maps headings onto the display
 * scale, which is far too large inside a chat bubble or a summary card, so the headings step down
 * to the title and label scale of the Material 3 Expressive type ramp instead.
 */
@Composable
fun appMarkdownTypography(): MarkdownTypography = markdownTypography(
    h1 = MaterialTheme.typography.headlineSmallEmphasized,
    h2 = MaterialTheme.typography.titleLargeEmphasized,
    h3 = MaterialTheme.typography.titleMediumEmphasized,
    h4 = MaterialTheme.typography.titleSmallEmphasized,
    h5 = MaterialTheme.typography.labelLargeEmphasized,
    h6 = MaterialTheme.typography.labelMediumEmphasized
)
