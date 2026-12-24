/*
 * Copyright 2021 The Android Open Source Project
 * Copyright 2026 Melendez
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Modifications for Caelum: Material 3 colours, RTL-aware active dot and a
 * reduced parameter list.
 */

package com.melendez.caelum.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue
import kotlin.math.sign

/**
 * Row of dots marking the current page of a [PagerState]
 *
 * Forked from Accompanist's HorizontalPagerIndicator, which is deprecated
 *
 * @param pagerState state of the pager to observe
 * @param modifier modifier applied to the whole indicator
 * @param pageCount number of dots, defaults to [PagerState.pageCount]
 * @param activeColor colour of the dot of the current page
 * @param inactiveColor colour of the remaining dots
 * @param indicatorWidth width of each dot
 * @param indicatorHeight height of each dot, defaults to [indicatorWidth]
 * @param spacing gap between two dots
 * @param indicatorShape shape of each dot
 */
@Composable
fun HorizontalPagerIndicator(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    pageCount: Int = pagerState.pageCount,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
    indicatorWidth: Dp = 10.dp,
    indicatorHeight: Dp = indicatorWidth,
    spacing: Dp = 8.dp,
    indicatorShape: Shape = CircleShape
) {
    val density = LocalDensity.current
    val indicatorWidthPx = with(density) { indicatorWidth.roundToPx() }
    val spacingPx = with(density) { spacing.roundToPx() }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Box(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) {
                Box(
                    modifier =
                        Modifier
                            .size(width = indicatorWidth, height = indicatorHeight)
                            .background(color = inactiveColor, shape = indicatorShape)
                )
            }
        }

        if (pageCount > 0) {
            // The dots are laid out right to left in RTL, so the active dot slides the other way
            val direction = if (isRtl) -1 else 1

            Box(
                modifier =
                    Modifier
                        // The pager state is read in the layout phase so that scrolling
                        // invalidates layout only, not the whole composition
                        .offset {
                            val currentPage = pagerState.currentPage
                            val pageOffset = pagerState.currentPageOffsetFraction
                            val nextPage =
                                (currentPage + pageOffset.sign.toInt()).coerceIn(0, pageCount - 1)
                            val scrollPosition =
                                (currentPage + (nextPage - currentPage) * pageOffset.absoluteValue)
                                    .coerceIn(0f, (pageCount - 1).toFloat())
                            val stepPx = (spacingPx + indicatorWidthPx) * scrollPosition

                            IntOffset(x = direction * stepPx.toInt(), y = 0)
                        }
                        .size(width = indicatorWidth, height = indicatorHeight)
                        .background(color = activeColor, shape = indicatorShape)
            )
        }
    }
}
