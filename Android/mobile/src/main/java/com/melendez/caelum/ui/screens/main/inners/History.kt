package com.melendez.caelum.ui.screens.main.inners

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.data.entity.ChatSession
import com.melendez.caelum.data.entity.ExamWithTotal
import com.melendez.caelum.svg.DynamicColorImageVectors
import com.melendez.caelum.svg.drawablevectors.download
import com.melendez.caelum.ui.components.Haptics.longPress
import com.melendez.caelum.ui.components.Haptics.select
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.Haptics.toggle
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.navigation.NavigationState
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.Screens
import com.melendez.caelum.ui.viewmodel.ExamViewModel
import com.melendez.caelum.ui.viewmodel.prophets.ChatSearchViewModel
import com.melendez.caelum.util.HistoryViewMode
import com.melendez.caelum.util.formatDateRange
import com.melendez.caelum.util.formatScoreInput
import com.melendez.caelum.util.percentage
import com.melendez.caelum.util.settings.PreferenceUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** Upper bound on the pull-to-refresh indicator, so it cannot outlive a silent re-query. */
private const val REFRESH_TIMEOUT_MILLIS = 500L

/** Percentage for the history list, two decimal places, e.g. `87.35%`. */
private fun formatPercent(value: Float): String = "%.2f%%".format(value)

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun History(
    paddingValues: PaddingValues? = null,
    navigator: Navigator,
    checkedIds: SnapshotStateList<Long>
) {
    val viewModel: ExamViewModel = viewModel()
    val preferenceUtil: PreferenceUtil = viewModel()
    val chatViewModel: ChatSearchViewModel = viewModel()
    val coroutineScope = rememberCoroutineScope()

    val storedSettings by preferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null)
    val viewMode = HistoryViewMode.fromValue(
        storedSettings?.historyViewMode ?: HistoryViewMode.DEFAULT.value
    )

    val searchBarState = rememberSearchBarState()
    val textFieldState = rememberTextFieldState()
    val key = textFieldState.text.toString()
    // Room already keeps every list live, so a pull-to-refresh just starts a fresh subscription
    var refreshTick by rememberSaveable { mutableIntStateOf(0) }
    var isRefreshing by rememberSaveable { mutableStateOf(false) }

    val examsResult by remember(key, refreshTick) {
        if (key.isBlank()) viewModel.exams else viewModel.search(key.trim())
    }.collectAsStateWithLifecycle(initialValue = null)
    val exams: List<ExamWithTotal> = examsResult.orEmpty()
    val sessionsResult by remember(key, refreshTick) {
        if (key.isBlank()) chatViewModel.sessions else chatViewModel.search(key.trim())
    }.collectAsStateWithLifecycle(initialValue = null)
    val sessions: List<ChatSession> = sessionsResult.orEmpty()
    // Either this subscription has yet to deliver anything, or the user has just pulled
    val loading = examsResult == null || sessionsResult == null || isRefreshing

    // A refreshed subscription emits as soon as its query returns. The timeout only guarantees the
    // indicator cannot stick when those rows come back identical to the ones already shown.
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(REFRESH_TIMEOUT_MILLIS.milliseconds)
            isRefreshing = false
        }
    }
    val isEditing = checkedIds.isNotEmpty()
    val haptics = rememberEnabledHaptics()
    val motionScheme = MaterialTheme.motionScheme

    // Selection must never outlive the rows it was taken from, otherwise the tri-state header and
    // the delete action would act on exams the user can no longer see
    LaunchedEffect(exams) {
        checkedIds.retainAll(exams.map { it.exam.id })
    }

    val rowPadding by animateDpAsState(
        targetValue = if (isEditing) 36.dp else 12.dp,
        label = "Checkbox spacing to expand or not"
    )
    val searchbarPadding by animateDpAsState(
        targetValue = if (searchBarState.currentValue == SearchBarValue.Expanded) 0.dp else 12.dp,
        label = "SearchBar spacing to expand or not"
    )

    val triState = when {
        exams.isNotEmpty() && exams.all { it.exam.id in checkedIds } -> ToggleableState.On
        exams.any { it.exam.id in checkedIds } -> ToggleableState.Indeterminate
        else -> ToggleableState.Off
    }
    val toggleTriState: () -> Unit = {
        haptics?.toggle(triState != ToggleableState.On)
        if (triState == ToggleableState.On) {
            checkedIds.clear()
        } else {
            checkedIds.clear()
            checkedIds.addAll(exams.map { it.exam.id })
        }
    }

    fun select(examId: Long, selected: Boolean) {
        if (selected) {
            if (examId !in checkedIds) {
                checkedIds.add(examId)
                haptics?.toggle(true)
            }
        } else {
            if (checkedIds.remove(examId)) haptics?.toggle(false)
        }
    }

    BackHandler(enabled = isEditing) {
        checkedIds.clear()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (exams.isEmpty() && !loading && key.isBlank()) {
                HistoryPlaceholder(
                    text = stringResource(R.string.no_history),
                    modifier = Modifier.weight(1f),
                    action = {
                        TextButton(
                            onClick = { navigator.navigate(Screens.DRP()) },
                            modifier = Modifier.padding(vertical = 3.dp)
                        ) {
                            Text(text = stringResource(id = R.string.add))
                        }
                    }
                )
            } else {
                val inputField = @Composable {
                    SearchBarDefaults.InputField(
                        textFieldState = textFieldState,
                        searchBarState = searchBarState,
                        onSearch = {
                            coroutineScope.launch { searchBarState.animateToCollapsed() }
                        },
                        placeholder = { Text(text = stringResource(R.string.search)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.search)
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                enabled = textFieldState.text.isNotEmpty() ||
                                        searchBarState.currentValue == SearchBarValue.Expanded,
                                onClick = {
                                    haptics?.tap()
                                    if (textFieldState.text.isNotEmpty()) {
                                        textFieldState.clearText()
                                    } else {
                                        coroutineScope.launch {
                                            searchBarState.animateToCollapsed()
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (textFieldState.text.isNotEmpty()) {
                                        stringResource(R.string.clear)
                                    } else {
                                        stringResource(R.string.close_bar)
                                    }
                                )
                            }
                        }
                    )
                }

                SearchBar(
                    state = searchBarState,
                    inputField = inputField,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = searchbarPadding)
                )

                ExpandedFullScreenSearchBar(
                    state = searchBarState,
                    inputField = inputField
                ) {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        if (exams.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.exam),
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        itemsIndexed(
                            exams,
                            key = { _, item -> "exam-${item.exam.id}" }) { index, item ->
                            ListItem(
                                headlineContent = { Text(item.exam.name) },
                                supportingContent = {
                                    Text(
                                        text = formatScoreInput(item.totalMark.toString()) + " · " +
                                                formatPercent(
                                                    percentage(
                                                        item.totalMark,
                                                        item.totalFullMark
                                                    )
                                                )
                                    )
                                },
                                modifier = Modifier.clickable {
                                    coroutineScope.launch { searchBarState.animateToCollapsed() }
                                    navigator.navigate(Screens.Detail(examId = item.exam.id))
                                },
                                leadingContent = {
                                    Icon(
                                        Icons.Rounded.School,
                                        contentDescription = item.exam.name
                                    )
                                }
                            )
                            if (index != exams.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                        if (sessions.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.llm_sessions),
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        itemsIndexed(
                            sessions,
                            key = { _, item -> "session-${item.id}" }) { index, item ->
                            ListItem(
                                headlineContent = {
                                    Text(item.title.ifBlank { stringResource(R.string.llm_new_session) })
                                },
                                modifier = Modifier.clickable {
                                    coroutineScope.launch {
                                        searchBarState.animateToCollapsed()
                                        chatViewModel.selectSession(item.id)
                                        navigator.navigate(Screens.Prophets())
                                    }
                                },
                                leadingContent = {
                                    Icon(
                                        Icons.Rounded.Forum,
                                        contentDescription = null
                                    )
                                }
                            )
                            if (index != sessions.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }
                }

                // Edit mode toolbar: the select-all checkbox that used to live in the column
                // header, next to the density switcher that is only offered while editing
                AnimatedVisibility(
                    visible = isEditing,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = rowPadding, end = 12.dp)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TriStateCheckbox(state = triState, onClick = toggleTriState)
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            HistoryViewMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = viewMode == mode,
                                    onClick = {
                                        if (viewMode != mode) {
                                            haptics?.select()
                                            preferenceUtil.updateHistoryViewMode(mode)
                                        }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = HistoryViewMode.entries.size
                                    )
                                ) {
                                    Text(text = stringResource(mode.labelRes()))
                                }
                            }
                        }
                    }
                }

                if (exams.isEmpty() && !loading) {
                    HistoryPlaceholder(
                        text = stringResource(R.string.no_search_result),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    SharedTransitionLayout {
                        AnimatedContent(
                            targetState = viewMode,
                            transitionSpec = {
                                (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
                                        fadeOut(motionScheme.defaultEffectsSpec()))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "HistoryDensityTransition"
                        ) { mode ->
                            Column {
                                val pullToRefreshState: PullToRefreshState =
                                    rememberPullToRefreshState()

                                PullToRefreshBox(
                                    isRefreshing = loading,
                                    onRefresh = {
                                        isRefreshing = true
                                        refreshTick++
                                    },
                                    state = pullToRefreshState,
                                    indicator = {
                                        PullToRefreshDefaults.LoadingIndicator(
                                            state = pullToRefreshState,
                                            isRefreshing = loading,
                                            modifier = Modifier.align(Alignment.TopCenter)
                                        )
                                    }
                                ) {
                                    if (mode == HistoryViewMode.LIST) {
                                        LazyColumn(
                                            modifier =
                                                if (paddingValues != null) {
                                                    Modifier.padding(
                                                        bottom = paddingValues.calculateBottomPadding()
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            contentPadding = PaddingValues(
                                                start = 12.dp,
                                                end = 12.dp,
                                                top = 6.dp,
                                                bottom = 6.dp
                                            ),
                                            // Expressive segmented lists keep their items visually connected
                                            verticalArrangement =
                                                Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                                        ) {
                                            itemsIndexed(
                                                exams,
                                                key = { _, item -> item.exam.id }
                                            ) { index, item ->
                                                SegmentedListItem(
                                                    supportingContent = {
                                                        Text(
                                                            text = formatPercent(
                                                                percentage(
                                                                    item.totalMark,
                                                                    item.totalFullMark
                                                                )
                                                            ),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(start = 8.dp)
                                                        )
                                                    },
                                                    onClick = {
                                                        if (isEditing) {
                                                            select(
                                                                item.exam.id,
                                                                item.exam.id !in checkedIds
                                                            )
                                                        } else {
                                                            navigator.navigate(Screens.Detail(examId = item.exam.id))
                                                        }
                                                    },
                                                    shapes = ListItemDefaults.segmentedShapes(
                                                        index = index,
                                                        count = exams.size
                                                    ),
                                                    colors = ListItemDefaults.colors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .animateItem(
                                                            fadeInSpec = motionScheme.defaultEffectsSpec(),
                                                            placementSpec = motionScheme.defaultSpatialSpec(),
                                                            fadeOutSpec = motionScheme.defaultEffectsSpec()
                                                        )
                                                        .sharedBounds(
                                                            sharedContentState =
                                                                rememberSharedContentState(key = "exam-card-${item.exam.id}"),
                                                            animatedVisibilityScope = this@AnimatedContent
                                                        ),
                                                    onLongClick = {
                                                        if (isEditing) {
                                                            checkedIds.clear()
                                                        } else {
                                                            haptics?.longPress()
                                                            checkedIds.add(item.exam.id)
                                                        }
                                                    },
                                                    leadingContent = {
                                                        AnimatedSelectionCheckbox(
                                                            visible = isEditing,
                                                            checked = item.exam.id in checkedIds,
                                                            onCheckedChange = {
                                                                select(item.exam.id, it)
                                                            }
                                                        )
                                                    },
                                                    content = {
                                                        Text(
                                                            text = item.exam.name,
                                                            modifier = Modifier.sharedBounds(
                                                                sharedContentState =
                                                                    rememberSharedContentState(key = "exam-name-${item.exam.id}"),
                                                                animatedVisibilityScope = this@AnimatedContent
                                                            ),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    trailingContent = {
                                                        Text(
                                                            text = formatScoreInput(
                                                                item.totalMark.toString()
                                                            ),
                                                            modifier = Modifier.sharedBounds(
                                                                sharedContentState =
                                                                    rememberSharedContentState(key = "exam-score-${item.exam.id}"),
                                                                animatedVisibilityScope = this@AnimatedContent
                                                            ),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            maxLines = 1
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    } else {
                                        // The compact and standard densities lay the cards out in an
                                        // adaptive grid, so phones get more columns than tablets
                                        LazyVerticalGrid(
                                            columns = GridCells.Adaptive(
                                                if (mode == HistoryViewMode.COMPACT) 110.dp else 160.dp
                                            ),
                                            modifier =
                                                if (paddingValues != null) {
                                                    Modifier.padding(
                                                        bottom = paddingValues.calculateBottomPadding()
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            contentPadding = PaddingValues(
                                                start = rowPadding,
                                                end = 12.dp,
                                                top = 6.dp,
                                                bottom = 6.dp
                                            )
                                        ) {
                                            items(exams, key = { it.exam.id }) { item ->
                                                GridExamCard(
                                                    modifier = Modifier.animateItem(
                                                        fadeInSpec = motionScheme.defaultEffectsSpec(),
                                                        placementSpec = motionScheme.defaultSpatialSpec(),
                                                        fadeOutSpec = motionScheme.defaultEffectsSpec()
                                                    ),
                                                    item = item,
                                                    mode = mode,
                                                    isEditing = isEditing,
                                                    selected = item.exam.id in checkedIds,
                                                    onClick = {
                                                        if (isEditing) {
                                                            select(
                                                                item.exam.id,
                                                                item.exam.id !in checkedIds
                                                            )
                                                        } else {
                                                            navigator.navigate(
                                                                Screens.Detail(examId = item.exam.id)
                                                            )
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (isEditing) {
                                                            checkedIds.clear()
                                                        } else {
                                                            haptics?.longPress()
                                                            checkedIds.add(item.exam.id)
                                                        }
                                                    },
                                                    sharedTransitionScope = this@SharedTransitionLayout,
                                                    animatedVisibilityScope = this@AnimatedContent
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The selection checkbox in a segmented list item's leading slot. It grows out of the item edge when
 * edit mode starts and shrinks away when it ends, using the theme's expressive motion scheme
 */
@Composable
private fun AnimatedSelectionCheckbox(
    visible: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = visible,
        enter = expandHorizontally(animationSpec = motionScheme.defaultSpatialSpec()) +
                fadeIn(animationSpec = motionScheme.defaultEffectsSpec()),
        exit = shrinkHorizontally(animationSpec = motionScheme.defaultSpatialSpec()) +
                fadeOut(animationSpec = motionScheme.defaultEffectsSpec())
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * The grid card behind the compact and standard densities: a small dashboard tile that shares its
 * bounds with the other cards and the list row during a mode transition. Selection is shown with a
 * stroke around the card, so no checkbox competes with the content
 */
@Composable
private fun GridExamCard(
    modifier: Modifier = Modifier,
    item: ExamWithTotal,
    mode: HistoryViewMode,
    isEditing: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    with(sharedTransitionScope) {
        val highlight by animateColorAsState(
            targetValue = if (isEditing && selected) {
                MaterialTheme.colorScheme.primary
            } else {
                Color.Transparent
            },
            label = "Grid card selection highlight"
        )

        Card(
            modifier = modifier
                .fillMaxWidth()
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(
                        key = "exam-card-${item.exam.id}"
                    ),
                    animatedVisibilityScope = animatedVisibilityScope
                )
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .border(width = 2.dp, color = highlight, shape = CardDefaults.shape)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (mode == HistoryViewMode.COMPACT) {
                    Text(
                        text = item.exam.name,
                        modifier = Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = "exam-name-${item.exam.id}"
                            ),
                            animatedVisibilityScope = animatedVisibilityScope
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatScoreInput(item.totalMark.toString()),
                        modifier = Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = "exam-score-${item.exam.id}"
                            ),
                            animatedVisibilityScope = animatedVisibilityScope
                        ),
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.exam.name,
                            modifier = Modifier
                                .weight(1f)
                                .sharedBounds(
                                    sharedContentState = rememberSharedContentState(
                                        key = "exam-name-${item.exam.id}"
                                    ),
                                    animatedVisibilityScope = animatedVisibilityScope
                                ),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.exam.isFavorite) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                    Text(
                        text = formatDateRange(item.exam.startDate, item.exam.endDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = examScoreSummary(item),
                        modifier = Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = "exam-score-${item.exam.id}"
                            ),
                            animatedVisibilityScope = animatedVisibilityScope
                        ),
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                }
            }
        }
    }
}

/**
 * The score summary of an exam for the standard card, e.g. `450 / 660 · 68%`. The percentage is
 * dropped while the exam carries no score, matching the desktop build
 */
private fun examScoreSummary(item: ExamWithTotal): String {
    val mark = formatScoreInput(item.totalMark.toString())
    if (item.totalFullMark <= 0f) return mark

    val fullMark = formatScoreInput(item.totalFullMark.toString())
    val percent = percentage(item.totalMark, item.totalFullMark).roundToInt()
    return "$mark / $fullMark · $percent%"
}

private fun HistoryViewMode.labelRes(): Int = when (this) {
    HistoryViewMode.COMPACT -> R.string.compact
    HistoryViewMode.STANDARD -> R.string.standard
    HistoryViewMode.LIST -> R.string.list
}

/**
 * Empty-state placeholder shared by the two history states: the download illustration over the
 * message that explains why the list is empty, with an optional action underneath. The picture is
 * decorative, so the message alone carries the meaning for screen readers
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HistoryPlaceholder(
    text: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {}
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // The illustration is capped by the height left above the message, so a short landscape
        // window shrinks it instead of letting it spill past the screen edge
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val illustrationSize = minOf(maxWidth * 0.6f, maxHeight)
            Box(
                modifier = Modifier.size(illustrationSize),
                contentAlignment = Alignment.Center
            ) {
                // A soft Material blob behind the illustration keeps the empty state from looking flat
                Box(
                    modifier = Modifier
                        .fillMaxSize(5f / 6f)
                        .clip(MaterialShapes.SoftBurst.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer)
                )
                Image(
                    painter = rememberVectorPainter(image = DynamicColorImageVectors.download()),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 16.dp)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.headlineSmallEmphasized
        )
        action()
    }
}

/**
 * Confirmation shown by the bottom bar's delete action. Owning the view model here keeps the three
 * main layouts free of save plumbing; clearing [checkedIds] is what takes every screen back out of
 * multi-select mode.
 */
@Composable
fun DeleteExamsDialog(
    checkedIds: SnapshotStateList<Long>,
    onDismiss: () -> Unit
) {
    val viewModel: ExamViewModel = viewModel()
    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.delete)
            )
        },
        title = { Text(text = stringResource(R.string.delete)) },
        text = { Text(text = stringResource(R.string.delete_exam_message)) },
        confirmButton = {
            Button(
                onClick = {
                    val examIds = checkedIds.toList()
                    checkedIds.clear()
                    onDismiss()
                    coroutineScope.launch { viewModel.deleteExams(examIds) }
                }
            ) { Text(text = stringResource(R.string.delete)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        }
    )
}

@Preview(device = "id:pixel_10_pro")
@Composable
fun History_Preview() {
    val navigationState = remember {
        NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    History(
        navigator = Navigator(navigationState),
        checkedIds = remember { mutableStateListOf() }
    )
}
