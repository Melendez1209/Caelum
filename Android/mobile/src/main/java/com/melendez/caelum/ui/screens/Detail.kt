package com.melendez.caelum.ui.screens

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.FloatingToolbarDefaults.floatingToolbarVerticalNestedScroll
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.data.entity.ExamScore
import com.melendez.caelum.data.entity.SubjectStat
import com.melendez.caelum.ui.components.AiSummaryCard
import com.melendez.caelum.ui.components.Haptics.select
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.Haptics.toggle
import com.melendez.caelum.ui.components.LocalActivity
import com.melendez.caelum.ui.components.ShareOptionsSheet
import com.melendez.caelum.ui.components.Tip
import com.melendez.caelum.ui.components.chart.ComboChart
import com.melendez.caelum.ui.components.chart.ScoreRadarChart
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.viewmodel.ExamViewModel
import com.melendez.caelum.ui.viewmodel.summary.AiSummaryViewModel
import com.melendez.caelum.ui.viewmodel.summary.SummaryKey
import com.melendez.caelum.util.averageDelta
import com.melendez.caelum.util.biometric.AppLockPolicy
import com.melendez.caelum.util.biometric.BiometricAuthenticator
import com.melendez.caelum.util.formatScoreInput
import com.melendez.caelum.util.llm.SummaryKind
import com.melendez.caelum.util.percentage
import com.melendez.caelum.util.rankOf
import com.melendez.caelum.util.recordedSubjectKeys
import com.melendez.caelum.util.settings.PreferenceUtil
import com.melendez.caelum.util.settings.examSubjectKeys
import com.melendez.caelum.util.settings.subjectKeyToStringResource
import com.melendez.caelum.util.share.ShareCardColors
import com.melendez.caelum.util.share.ShareManager
import com.melendez.caelum.util.totalFullMark
import com.melendez.caelum.util.totalMark
import kotlinx.coroutines.launch

/** `685` rather than `685.0`, matching the way marks are typed on the input screen. */
private fun formatScore(value: Float): String = formatScoreInput(value.toString())

private fun formatPercent(value: Float): String = "%.1f%%".format(value)

private fun formatSigned(value: Float): String = "%+.1f".format(value)

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun Detail(navigator: Navigator, examId: Long = 0L) {

    val viewModel: ExamViewModel = viewModel()
    val coroutineScope = rememberCoroutineScope()

    val examWithScores by remember(examId) { viewModel.examWithScores(examId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val exams by remember { viewModel.exams }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val stats by remember(examId) { viewModel.subjectStats(examId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val exam = examWithScores?.exam
    val scores = examWithScores?.scores.orEmpty()

    val summaryViewModel: AiSummaryViewModel = viewModel()
    // Re-bind when the exam or its scores change, so an edit replaces the cached summaries
    LaunchedEffect(examId, examWithScores) {
        summaryViewModel.bind(
            examId = examId,
            kinds = listOf(SummaryKind.OVERVIEW, SummaryKind.ADVICE)
        )
    }
    val summaryCards by summaryViewModel.cards.collectAsStateWithLifecycle()

    val isFavorite by viewModel.isFavorite(examId)
        .collectAsStateWithLifecycle(initialValue = false)
    val behaviorTop = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val haptics = rememberEnabledHaptics()
    var expanded by rememberSaveable { mutableStateOf(true) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showShareSheet by rememberSaveable { mutableStateOf(false) }
    val scrollBehavior = BottomAppBarDefaults.exitAlwaysScrollBehavior()

    val preferenceUtil: PreferenceUtil = viewModel()
    val settings by preferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null)

    val activity = LocalActivity.current

    // The card is painted with the appearance on screen, so it matches the user's theme
    val shareCardColors = ShareCardColors.from(MaterialTheme.colorScheme)

    val verifyTitle = stringResource(R.string.privacy_verify_title)
    val verifySubtitle = stringResource(R.string.privacy_verify_subtitle)

    val shareNeedsVerification = AppLockPolicy.shouldVerifyOnShare(
        biometricLockEnabled = settings?.biometricLockEnabled == true,
        shareAuthRequired = settings?.shareAuthRequired == true,
    )

    // Opens the share sheet, asking for identity verification first when the privacy setting
    // asks for it. Each share action is verified, even within the same process
    val requestShare: () -> Unit = {
        val fragmentActivity = activity as? FragmentActivity
        if (shareNeedsVerification && fragmentActivity != null) {
            BiometricAuthenticator.authenticate(
                activity = fragmentActivity,
                title = verifyTitle,
                subtitle = verifySubtitle,
                onSuccess = { showShareSheet = true },
                onCancelled = {},
            )
        } else {
            showShareSheet = true
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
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
                        showDeleteDialog = false
                        coroutineScope.launch {
                            viewModel.deleteExam(examId)
                            navigator.goBack()
                        }
                    }
                ) { Text(text = stringResource(R.string.delete)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showShareSheet && examWithScores != null) {
        val context = LocalContext.current
        val examData = examWithScores!!
        // Resolve subject names in the @Composable context so they are configuration-aware
        val subjectNames = examData.scores.associate { score ->
            score.subjectKey to stringResource(subjectKeyToStringResource(score.subjectKey))
        }
        ShareOptionsSheet(
            onDismiss = { showShareSheet = false },
            onShareAsImage = {
                ShareManager.shareAsImage(
                    context = context,
                    examWithScores = examData,
                    allExams = exams,
                    subjectNameResolver = { key -> subjectNames[key] ?: key },
                    colors = shareCardColors
                )
            },
            onShareAsText = {
                ShareManager.shareAsText(
                    context = context,
                    examWithScores = examData,
                    allExams = exams,
                    subjectStats = stats,
                    subjectNameResolver = { key -> subjectNames[key] ?: key }
                )
            }
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(text = exam?.name ?: stringResource(id = R.string.exam)) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics?.tap()
                            navigator.goBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.back)
                        )
                    }
                },
                scrollBehavior = behaviorTop
            )
        }
    ) { innerPadding ->
        // Only subjects that actually carry a score are shown, both as tabs and as rows in the
        // "All" tab. The selection is therefore stored as a subject key rather than an index:
        // when the tab row shrinks, an unknown key simply falls back to the "All" tab instead of
        // pointing at another subject or running past the end of the list
        val scoredKeys = recordedSubjectKeys(examSubjectKeys, scores)
        val courseTabs = buildList {
            addAll(listOf("" to stringResource(R.string.all)))
            scoredKeys.mapTo(this) { it to stringResource(subjectKeyToStringResource(it)) }
            add("comparison" to stringResource(R.string.comparison))
        }
        val pagerState = rememberPagerState(pageCount = { courseTabs.size })

        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {

            HorizontalFloatingToolbar(
                expanded = expanded,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -ScreenOffset)
                    .zIndex(1f),
                leadingContent = {
                    Tip(null, text = stringResource(R.string.share)) {
                        IconButton(
                            onClick = {
                                haptics?.tap()
                                requestShare()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.share)
                            )
                        }
                    }
                    Tip(text = stringResource(R.string.print)) {
                        IconButton(onClick = { /*TODO*/ }) {
                            Icon(
                                imageVector = Icons.Rounded.Print,
                                contentDescription = stringResource(R.string.print)
                            )
                        }
                    }
                },
                trailingContent = {
                    Tip(text = stringResource(R.string.edit)) {
                        IconButton(
                            onClick = {
                                navigator.navigate(
                                    Screens.DRP(
                                        examId = examId,
                                        startDate = exam?.startDate ?: 0L,
                                        endDate = exam?.endDate ?: 0L
                                    )
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.edit)
                            )
                        }
                    }
                    Tip(text = stringResource(if (isFavorite) R.string.remove_favourite else R.string.add_favourite)) {
                        IconButton(
                            onClick = {
                                haptics?.toggle(!isFavorite)
                                coroutineScope.launch {
                                    viewModel.toggleFavorite(examId)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (!isFavorite) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite,
                                contentDescription = stringResource(if (isFavorite) R.string.remove_favourite else R.string.add_favourite)
                            )
                        }
                    }
                    Tip(text = stringResource(R.string.delete)) {
                        IconButton(
                            onClick = {
                                haptics?.tap()
                                showDeleteDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.delete)
                            )
                        }
                    }

                }
            ) {
                FilledIconButton(
                    modifier = Modifier.width(64.dp),
                    onClick = { navigator.navigate(Screens.Prophets(examId = examId)) }
                ) {
                    Icon(
                        Icons.Rounded.SmartToy,
                        stringResource(R.string.prophets)
                    )
                }
            }

            if (exam == null) {
                // The row has not arrived from Room yet, or it has just been deleted
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {}
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    SecondaryScrollableTabRow(selectedTabIndex = pagerState.currentPage) {
                        courseTabs.forEachIndexed { index, [_, title] ->
                            Tab(
                                selected = index == pagerState.currentPage,
                                onClick = {
                                    if (index != pagerState.currentPage) haptics?.select()
                                    coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                },
                                text = { Text(text = title) }
                            )
                        }
                    }
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(behaviorTop.nestedScrollConnection)
                            .floatingToolbarVerticalNestedScroll(
                                expanded = expanded,
                                onExpand = { expanded = true },
                                onCollapse = { expanded = false }
                            )
                    ) { page ->
                        LazyColumn(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (page == 0) {
                                item(key = "stats") {
                                    StatsCard(
                                        totalMark = totalMark(scores),
                                        totalFullMark = totalFullMark(scores),
                                        rank = rankOf(examId, exams),
                                        examCount = exams.size,
                                        historicalPercentages = exams
                                            .filter { it.exam.id != examId }
                                            .map { (val totalMark, val totalFullMark) ->
                                                percentage(totalMark, totalFullMark)
                                            }
                                    )
                                }
                                item(key = "radar_chart") {
                                    ScoreRadarChart(scores = scores)
                                }
                                listOf(SummaryKind.OVERVIEW, SummaryKind.ADVICE).forEach { kind ->
                                    item(key = "ai_summary_${kind.name}") {
                                        val card = summaryCards[SummaryKey(kind, examId)]
                                        if (card != null && card.visible) {
                                            AiSummaryCard(
                                                title = stringResource(kind.titleRes),
                                                content = card.content,
                                                loading = card.loading,
                                                onRefresh = {
                                                    summaryViewModel.refresh(kind, examId)
                                                }
                                            )
                                        }
                                    }
                                }
                                items(scoredKeys, key = { it }) { subjectKey ->
                                    SubjectRow(
                                        label = stringResource(subjectKeyToStringResource(subjectKey)),
                                        score = scores.firstOrNull { it.subjectKey == subjectKey },
                                        stat = stats.firstOrNull { it.subjectKey == subjectKey }
                                    )
                                }
                            } else if (courseTabs[page].first == "comparison") {
                                item(key = "comparison_chart") {
                                    val averageMark = exams
                                        .filter { it.exam.id != examId }
                                        .map { it.totalMark }
                                        .takeIf { it.isNotEmpty() }
                                        ?.average()
                                        ?.toFloat() ?: 0f
                                    ComboChart(
                                        exams = exams,
                                        averageLine = averageMark
                                    )
                                }
                            } else {
                                val subjectKey = courseTabs[page].first
                                item(key = subjectKey) {
                                    SubjectRow(
                                        label = stringResource(subjectKeyToStringResource(subjectKey)),
                                        score = scores.firstOrNull { it.subjectKey == subjectKey },
                                        stat = stats.firstOrNull { it.subjectKey == subjectKey }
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

/** The cross-exam summary shown as the first row of the "All" tab. */
@Composable
private fun StatsCard(
    totalMark: Float,
    totalFullMark: Float,
    rank: Int,
    examCount: Int,
    historicalPercentages: List<Float>
) {
    val currentPercentage = percentage(totalMark, totalFullMark)
    val historicalAverage = historicalPercentages.takeIf { it.isNotEmpty() }
        ?.average()
        ?.toFloat()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatRow(
                label = stringResource(R.string.total_score),
                value = "${formatScore(totalMark)} / ${formatScore(totalFullMark)}" +
                        " (${formatPercent(currentPercentage)})"
            )
            StatRow(
                label = stringResource(R.string.rank),
                value = "$rank / $examCount"
            )
            if (historicalAverage != null) {
                StatRow(
                    label = stringResource(R.string.history_average),
                    value = formatPercent(historicalAverage) +
                            " (${formatSigned(currentPercentage - historicalAverage)})"
                )
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMediumEmphasized
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLargeEmphasized
        )
    }
}

/** One subject's mark, with its distance from the student's own historical average. */
@Composable
private fun SubjectRow(label: String, score: ExamScore?, stat: SubjectStat?) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMediumEmphasized
            )
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text =
                        if (score == null) {
                            "—"
                        } else {
                            "${formatScore(score.mark)} / ${formatScore(score.fullMark)}"
                        },
                    style = MaterialTheme.typography.bodyLarge
                )
                val delta = score?.let { (val mark, val fullMark) ->
                    averageDelta(mark, fullMark, stat)
                }
                if (stat != null && delta != null) {
                    Text(
                        text = stringResource(R.string.history_average) +
                                " ${formatPercent(percentage(stat.avgMark, stat.avgFullMark))}" +
                                " (${formatSigned(delta)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
