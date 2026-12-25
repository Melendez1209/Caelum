package com.melendez.caelum.ui.screens.main

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.AppLockGate
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.Haptics.toggle
import com.melendez.caelum.ui.components.LocalActivity
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.SecureScreen
import com.melendez.caelum.ui.components.ShareOptionsSheet
import com.melendez.caelum.ui.components.UnreadBadge
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.navigation.rememberNavigationState
import com.melendez.caelum.ui.screens.Prophets
import com.melendez.caelum.ui.screens.main.inners.DeleteExamsDialog
import com.melendez.caelum.ui.screens.main.inners.History
import com.melendez.caelum.ui.screens.main.inners.Home
import com.melendez.caelum.ui.screens.main.inners.Me
import com.melendez.caelum.ui.viewmodel.ExamViewModel
import com.melendez.caelum.util.ScreenType
import com.melendez.caelum.util.biometric.AppLockPolicy
import com.melendez.caelum.util.biometric.BiometricAuthenticator
import com.melendez.caelum.util.biometric.ProtectedScreen
import com.melendez.caelum.util.biometric.toProtectedScreenSet
import com.melendez.caelum.util.llm.AssistantGraph
import com.melendez.caelum.util.print.PrintManager
import com.melendez.caelum.util.settings.PreferenceUtil
import com.melendez.caelum.util.settings.subjectKeyToStringResource
import com.melendez.caelum.util.share.ShareCardColors
import com.melendez.caelum.util.share.ShareManager
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun MainScreen(navigator: Navigator) {

    val screenType = LocalScreenType.current
    val screens = listOf(Screens.Home, Screens.History, Screens.Prophets, Screens.Me)
    val context = LocalContext.current
    val viewModel: ExamViewModel = viewModel()

    // The generated cards follow the appearance on screen, so they match the user's theme
    val shareCardColors = ShareCardColors.from(MaterialTheme.colorScheme)

    // The assistant tab counts the conversations holding a reply that finished while they were not
    // on screen, so the count follows the table and clears itself once a conversation is read
    val unreadSessions by remember(context) {
        AssistantGraph.get(context).chatRepository.unreadSessionCount
    }.collectAsStateWithLifecycle(initialValue = 0)

    // The history list's selection is held here so every layout shares one source of truth for
    // multi-select mode and for the delete confirmation
    val checkedIds = remember { mutableStateListOf<Long>() }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showShareSheet by rememberSaveable { mutableStateOf(false) }

    val preferenceUtil: PreferenceUtil = viewModel()
    val settings by preferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null)

    val activity = LocalActivity.current
    val verifyTitle = stringResource(R.string.privacy_verify_title)
    val verifySubtitle = stringResource(R.string.privacy_verify_subtitle)

    // Sharing marks from the history list needs the same verification as the detail screen, so
    // the privacy toggle cannot be bypassed by sharing from here
    val shareNeedsVerification = AppLockPolicy.shouldVerifyOnShare(
        biometricLockEnabled = settings?.biometricLockEnabled == true,
        shareAuthRequired = settings?.shareAuthRequired == true,
    )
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

    val exams by remember { viewModel.exams }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // The history tab lives inside the main scaffold, so its gate is applied where the tab renders.
    // An empty history has nothing to protect, so neither the prompt nor the screenshot block
    // appears until a record exists
    val historyProtected = settings?.biometricLockEnabled == true &&
            ProtectedScreen.HISTORY in (settings?.protectedScreens ?: "").toProtectedScreenSet() &&
            exams.isNotEmpty()
    val historySecure = settings?.secureFlagEnabled == true &&
            ProtectedScreen.HISTORY in (settings?.protectedScreens ?: "").toProtectedScreenSet() &&
            exams.isNotEmpty()

    // The exam to share/favourite: the first selected one, or the most recent exam when nothing is selected
    val targetExamId = checkedIds.firstOrNull() ?: exams.firstOrNull()?.exam?.id
    val shareExamWithScores by remember(targetExamId) {
        viewModel.examWithScores(
            targetExamId ?: 0L
        )
    }
        .collectAsStateWithLifecycle(initialValue = null)
    val shareStats by remember(targetExamId) { viewModel.subjectStats(targetExamId ?: 0L) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Favourite state for the target exam
    val isFavorite by remember(targetExamId) { viewModel.isFavorite(targetExamId ?: 0L) }
        .collectAsStateWithLifecycle(initialValue = false)

    // Whether any selected exam is not favourited, so the favourite action can bulk-toggle
    val hasUnfavourite by remember(checkedIds.toList()) {
        viewModel.hasUnfavourite(checkedIds.toList())
    }.collectAsStateWithLifecycle(initialValue = false)

    val onToggleFavorites: (Boolean) -> Unit = { favorite ->
        kotlinx.coroutines.MainScope().launch {
            viewModel.toggleFavorites(checkedIds.toList(), favorite)
        }
    }

    // Resolve subject names in the @Composable context so they are configuration-aware
    val shareSubjectNames = shareExamWithScores?.scores?.associate { score ->
        score.subjectKey to stringResource(subjectKeyToStringResource(score.subjectKey))
    } ?: emptyMap()

    // All selected exams for batch operations
    val selectedExamIds = checkedIds.toList()
    val selectedExamsWithScores by remember(selectedExamIds) {
        if (selectedExamIds.isEmpty()) {
            flowOf(emptyList())
        } else {
            viewModel.examsWithScoresByIds(selectedExamIds)
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val onRequestPrint: () -> Unit = {
        val examsToPrint = if (selectedExamIds.isNotEmpty()) {
            selectedExamsWithScores
        } else {
            shareExamWithScores?.let { listOf(it) } ?: emptyList()
        }
        if (examsToPrint.isNotEmpty()) {
            PrintManager.printExams(
                context = context,
                examWithScoresList = examsToPrint,
                allExams = exams,
                subjectNameResolver = { key: String -> shareSubjectNames[key] ?: key },
                colors = shareCardColors
            )
        }
    }

    if (showDeleteDialog) {
        DeleteExamsDialog(
            checkedIds = checkedIds,
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showShareSheet) {
        val examsToShare = if (checkedIds.isNotEmpty()) {
            selectedExamsWithScores
        } else {
            shareExamWithScores?.let { listOf(it) } ?: emptyList()
        }

        if (examsToShare.isNotEmpty()) {
            val subjectNames = examsToShare.flatMap { it.scores }
                .associate { score ->
                    score.subjectKey to stringResource(subjectKeyToStringResource(score.subjectKey))
                }

            if (examsToShare.size == 1) {
                ShareOptionsSheet(
                    onDismiss = { showShareSheet = false },
                    onShareAsImage = {
                        ShareManager.shareAsImage(
                            context = context,
                            examWithScores = examsToShare.first(),
                            allExams = exams,
                            subjectNameResolver = { key -> subjectNames[key] ?: key },
                            colors = shareCardColors
                        )
                    },
                    onShareAsText = {
                        ShareManager.shareAsText(
                            context = context,
                            examWithScores = examsToShare.first(),
                            allExams = exams,
                            subjectStats = shareStats,
                            subjectNameResolver = { key -> subjectNames[key] ?: key }
                        )
                    }
                )
            } else {
                ShareManager.shareAsImages(
                    context = context,
                    examWithScoresList = examsToShare,
                    allExams = exams,
                    subjectNameResolver = { key -> subjectNames[key] ?: key },
                    colors = shareCardColors
                )
                showShareSheet = false
            }
        }
    }

    val navigationState = rememberNavigationState(
        startRoute = Screens.Home,
        topLevelRoutes = screens.toSet()
    )
    val haptics = rememberEnabledHaptics()
    val innerNavigator = remember(navigationState, haptics) {
        Navigator(navigationState) { haptics?.tap() }
    }

    BackHandler(
        enabled = navigator.state.topLevelRoute == com.melendez.caelum.ui.screens.Screens.Main
                && navigationState.topLevelRoute != Screens.Home
    ) {
        innerNavigator.navigate(Screens.Home)
    }

    when (screenType) {
        ScreenType.Compact -> Main_Compact(
            navigator = navigator,
            innerNavigator = innerNavigator,
            screens = screens,
            navigationState = navigationState,
            unreadSessions = unreadSessions,
            checkedIds = checkedIds,
            onRequestDelete = { showDeleteDialog = true },
            onRequestShare = requestShare,
            targetExamId = targetExamId,
            isFavorite = isFavorite,
            onToggleFavorite = { examId ->
                kotlinx.coroutines.MainScope().launch {
                    viewModel.toggleFavorite(examId)
                }
            },
            hasUnfavourite = hasUnfavourite,
            onToggleFavorites = onToggleFavorites,
            historyProtected = historyProtected,
            historySecure = historySecure,
            onRequestPrint = onRequestPrint
        )

        ScreenType.Medium -> Main_Medium(
            navigator = navigator,
            innerNavigator = innerNavigator,
            screens = screens,
            navigationState = navigationState,
            unreadSessions = unreadSessions,
            checkedIds = checkedIds,
            onRequestDelete = { showDeleteDialog = true },
            onRequestShare = requestShare,
            targetExamId = targetExamId,
            isFavorite = isFavorite,
            onToggleFavorite = { examId ->
                kotlinx.coroutines.MainScope().launch {
                    viewModel.toggleFavorite(examId)
                }
            },
            hasUnfavourite = hasUnfavourite,
            onToggleFavorites = onToggleFavorites,
            historyProtected = historyProtected,
            historySecure = historySecure,
            onRequestPrint = onRequestPrint
        )

        ScreenType.Expanded -> Main_Expanded(
            navigator = navigator,
            innerNavigator = innerNavigator,
            screens = screens,
            navigationState = navigationState,
            unreadSessions = unreadSessions,
            checkedIds = checkedIds,
            onRequestDelete = { showDeleteDialog = true },
            onRequestShare = requestShare,
            targetExamId = targetExamId,
            isFavorite = isFavorite,
            onToggleFavorite = { examId ->
                kotlinx.coroutines.MainScope().launch {
                    viewModel.toggleFavorite(examId)
                }
            },
            hasUnfavourite = hasUnfavourite,
            onToggleFavorites = onToggleFavorites,
            historyProtected = historyProtected,
            historySecure = historySecure,
            onRequestPrint = onRequestPrint
        )
    }
}

@Composable
fun Main_Compact(
    navigator: Navigator,
    innerNavigator: Navigator,
    screens: List<Screens>,
    navigationState: com.melendez.caelum.ui.navigation.NavigationState,
    unreadSessions: Int,
    checkedIds: SnapshotStateList<Long>,
    onRequestDelete: () -> Unit,
    onRequestShare: () -> Unit,
    targetExamId: Long?,
    isFavorite: Boolean,
    onToggleFavorite: (Long) -> Unit,
    hasUnfavourite: Boolean,
    onToggleFavorites: (Boolean) -> Unit,
    historyProtected: Boolean,
    historySecure: Boolean,
    onRequestPrint: () -> Unit
) {

    val isEditing = checkedIds.isNotEmpty()
    val haptics = rememberEnabledHaptics()
    val motionScheme = MaterialTheme.motionScheme
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            if (!isEditing) {
                ShortNavigationBar(arrangement = ShortNavigationBarArrangement.EqualWeight) {
                    screens.forEach { screen ->
                        ShortNavigationBarItem(
                            selected = screen == navigationState.topLevelRoute,
                            onClick = {
                                innerNavigator.navigate(screen)
                                if (screen.router != Screens.History.router) {
                                    checkedIds.clear()
                                }
                            },
                            icon = {
                                TabIcon(
                                    screen = screen,
                                    selected = screen == navigationState.topLevelRoute,
                                    unreadSessions = unreadSessions
                                )
                            },
                            label = {
                                Text(text = stringResource(id = screen.resourceId))
                            }
                        )
                    }
                }
            } else {
                // A wrapping Box keeps the toolbar sized by its content; fillMaxWidth directly on the
                // toolbar would force minWidth to the screen width and crash its internal measure pass
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HorizontalFloatingToolbar(
                        expanded = true,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        floatingActionButton = {
                            FloatingActionButton(
                                onClick = {
                                    haptics?.tap()
                                    onRequestDelete()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.delete)
                                )
                            }
                        }
                    ) {
                        IconButton(
                            onClick = {
                                haptics?.tap()
                                onRequestShare()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.share)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics?.tap()
                                onRequestPrint()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Print,
                                contentDescription = stringResource(R.string.print)
                            )
                        }
                        IconButton(
                            onClick = { navigator.navigate(com.melendez.caelum.ui.screens.Screens.DRP()) },
                            enabled = checkedIds.size <= 1
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.edit)
                            )
                        }
                        IconButton(
                            onClick = {
                                val favourite =
                                    if (checkedIds.isEmpty()) !isFavorite else hasUnfavourite
                                haptics?.toggle(favourite)
                                if (checkedIds.isEmpty()) {
                                    targetExamId?.let { onToggleFavorite(it) }
                                } else {
                                    onToggleFavorites(hasUnfavourite)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (checkedIds.isEmpty()) {
                                    if (!isFavorite) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite
                                } else {
                                    if (hasUnfavourite) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite
                                },
                                contentDescription = stringResource(
                                    if (checkedIds.isEmpty()) {
                                        if (isFavorite) R.string.remove_favourite else R.string.add_favourite
                                    } else {
                                        if (hasUnfavourite) R.string.add_favourite else R.string.remove_favourite
                                    }
                                )
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!isEditing && navigationState.topLevelRoute != Screens.Prophets) {
                FloatingActionButtonMenu(
                    expanded = fabMenuExpanded,
                    button = {
                        FloatingActionButton(
                            onClick = {
                                haptics?.tap()
                                fabMenuExpanded = !fabMenuExpanded
                            }
                        ) {
                            Icon(
                                imageVector = if (fabMenuExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.add)
                            )
                        }
                    }
                ) {
                    FloatingActionButtonMenuItem(
                        onClick = {
                            fabMenuExpanded = false
                            navigator.navigate(com.melendez.caelum.ui.screens.Screens.DRP())
                        },
                        icon = {
                            Icon(imageVector = Icons.Rounded.Edit, contentDescription = null)
                        },
                        text = { Text(text = stringResource(R.string.add)) }
                    )
                    FloatingActionButtonMenuItem(
                        onClick = {
                            fabMenuExpanded = false
                            navigator.navigate(com.melendez.caelum.ui.screens.Screens.Prophets())
                        },
                        icon = {
                            Icon(imageVector = Icons.Rounded.SmartToy, contentDescription = null)
                        },
                        text = { Text(text = stringResource(R.string.prophets)) }
                    )
                }
            }
        }
    ) { paddings ->
        Crossfade(
            targetState = navigationState.topLevelRoute,
            animationSpec = motionScheme.defaultEffectsSpec(),
            label = "InnerTabTransition"
        ) { screen ->
            when (screen) {
                Screens.Home -> Home(paddingValues = paddings)
                Screens.History -> SecureScreen(enabled = historySecure) {
                    AppLockGate(
                        biometricLockEnabled = historyProtected,
                        onCancel = { navigator.goBack() },
                    ) {
                        History(
                            paddingValues = paddings,
                            navigator = navigator,
                            checkedIds = checkedIds
                        )
                    }
                }

                Screens.Prophets -> Prophets(
                    navigator = navigator,
                    onBack = { innerNavigator.goBack() },
                    contentPadding = paddings,
                    showBackButton = false
                )

                Screens.Me -> Me(
                    navigator = navigator,
                    paddingValues = paddings
                )
            }
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun Main_Medium(
    navigator: Navigator,
    innerNavigator: Navigator,
    screens: List<Screens>,
    navigationState: com.melendez.caelum.ui.navigation.NavigationState,
    unreadSessions: Int,
    checkedIds: SnapshotStateList<Long>,
    onRequestDelete: () -> Unit,
    onRequestShare: () -> Unit,
    targetExamId: Long?,
    isFavorite: Boolean,
    onToggleFavorite: (Long) -> Unit,
    hasUnfavourite: Boolean,
    onToggleFavorites: (Boolean) -> Unit,
    historyProtected: Boolean,
    historySecure: Boolean,
    onRequestPrint: () -> Unit
) {

    val isEditing = checkedIds.isNotEmpty()
    val haptics = rememberEnabledHaptics()
    val motionScheme = MaterialTheme.motionScheme
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val wideNavigationRailState = rememberWideNavigationRailState()
    val wideNavigationRailScope = rememberCoroutineScope()

    val expandedLabel = stringResource(R.string.expanded)
    val collapsedLabel = stringResource(R.string.collapsed)

    Surface(modifier = Modifier.fillMaxSize()) {
        Row {
            WideNavigationRail(state = wideNavigationRailState) {

                IconButton(
                    modifier = Modifier
                        .padding(start = 24.dp)
                        .semantics {
                            stateDescription =
                                if (wideNavigationRailState.currentValue == WideNavigationRailValue.Expanded) {
                                    expandedLabel
                                } else {
                                    collapsedLabel
                                }
                        },
                    onClick = { wideNavigationRailScope.launch { if (wideNavigationRailState.targetValue == WideNavigationRailValue.Expanded) wideNavigationRailState.collapse() else wideNavigationRailState.expand() } }
                ) {
                    Icon(
                        imageVector =
                            if (wideNavigationRailState.targetValue == WideNavigationRailValue.Expanded) Icons.AutoMirrored.Rounded.MenuOpen
                            else Icons.Rounded.Menu,
                        contentDescription =
                            if (wideNavigationRailState.targetValue == WideNavigationRailValue.Expanded)
                                expandedLabel else collapsedLabel
                    )
                }

                screens.forEach { screen ->
                    WideNavigationRailItem(
                        selected = screen == navigationState.topLevelRoute,
                        onClick = {
                            innerNavigator.navigate(screen)
                            checkedIds.clear()
                        },
                        icon = {
                            TabIcon(
                                screen = screen,
                                selected = screen == navigationState.topLevelRoute,
                                unreadSessions = unreadSessions
                            )
                        }, label = {
                            Text(text = stringResource(id = screen.resourceId))
                        },
                        railExpanded = wideNavigationRailState.currentValue == WideNavigationRailValue.Expanded
                    )
                }
            }
            Scaffold(
                bottomBar = {
                    if (isEditing) {

                        // A wrapping Box keeps the toolbar sized by its content; fillMaxWidth directly on
                        // the toolbar would force minWidth to the screen width and crash its internal
                        // measure pass
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            HorizontalFloatingToolbar(
                                expanded = true,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                floatingActionButton = {
                                    FloatingActionButton(
                                        onClick = {
                                            haptics?.tap()
                                            onRequestDelete()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.delete)
                                        )
                                    }
                                }
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics?.tap()
                                        onRequestShare()
                                    },
                                    enabled = checkedIds.size <= 1
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.share)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics?.tap()
                                        onRequestPrint()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Print,
                                        contentDescription = stringResource(R.string.print)
                                    )
                                }
                                IconButton(
                                    onClick = { navigator.navigate(com.melendez.caelum.ui.screens.Screens.DRP()) },
                                    enabled = checkedIds.size <= 1
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.edit)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val favourite =
                                            if (checkedIds.isEmpty()) !isFavorite else hasUnfavourite
                                        haptics?.toggle(favourite)
                                        if (checkedIds.isEmpty()) {
                                            targetExamId?.let { onToggleFavorite(it) }
                                        } else {
                                            onToggleFavorites(hasUnfavourite)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (checkedIds.isEmpty()) {
                                            if (!isFavorite) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite
                                        } else {
                                            if (hasUnfavourite) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite
                                        },
                                        contentDescription = stringResource(
                                            if (checkedIds.isEmpty()) {
                                                if (isFavorite) R.string.remove_favourite else R.string.add_favourite
                                            } else {
                                                if (hasUnfavourite) R.string.add_favourite else R.string.remove_favourite
                                            }
                                        )
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (!isEditing && navigationState.topLevelRoute != Screens.Prophets) {
                        FloatingActionButtonMenu(
                            expanded = fabMenuExpanded,
                            button = {
                                LargeFloatingActionButton(
                                    onClick = {
                                        haptics?.tap()
                                        fabMenuExpanded = !fabMenuExpanded
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (fabMenuExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.add)
                                    )
                                }
                            }
                        ) {
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    fabMenuExpanded = false
                                    navigator.navigate(com.melendez.caelum.ui.screens.Screens.DRP())
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null
                                    )
                                },
                                text = { Text(text = stringResource(R.string.add)) }
                            )
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    fabMenuExpanded = false
                                    navigator.navigate(com.melendez.caelum.ui.screens.Screens.Prophets())
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SmartToy,
                                        contentDescription = null
                                    )
                                },
                                text = { Text(text = stringResource(R.string.prophets)) }
                            )
                        }
                    }
                }
            ) { paddings ->
                Crossfade(
                    targetState = navigationState.topLevelRoute,
                    animationSpec = motionScheme.defaultEffectsSpec(),
                    label = "InnerTabTransition"
                ) { screen ->
                    when (screen) {
                        Screens.Home -> Home(paddingValues = paddings)
                        Screens.History -> SecureScreen(enabled = historySecure) {
                            AppLockGate(
                                biometricLockEnabled = historyProtected,
                                onCancel = { navigator.goBack() },
                            ) {
                                History(
                                    paddingValues = paddings,
                                    navigator = navigator,
                                    checkedIds = checkedIds
                                )
                            }
                        }

                        Screens.Prophets -> Prophets(
                            navigator = navigator,
                            onBack = { innerNavigator.goBack() },
                            contentPadding = paddings,
                            showBackButton = false
                        )

                        Screens.Me -> Me(
                            navigator = navigator,
                            paddingValues = paddings
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun Main_Expanded(
    navigator: Navigator,
    innerNavigator: Navigator,
    screens: List<Screens>,
    navigationState: com.melendez.caelum.ui.navigation.NavigationState,
    unreadSessions: Int,
    checkedIds: SnapshotStateList<Long>,
    onRequestDelete: () -> Unit,
    onRequestShare: () -> Unit,
    targetExamId: Long?,
    isFavorite: Boolean,
    onToggleFavorite: (Long) -> Unit,
    hasUnfavourite: Boolean,
    onToggleFavorites: (Boolean) -> Unit,
    historyProtected: Boolean,
    historySecure: Boolean,
    onRequestPrint: () -> Unit
) {

    val isEditing = checkedIds.isNotEmpty()
    val haptics = rememberEnabledHaptics()
    val motionScheme = MaterialTheme.motionScheme
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize()) {
        PermanentNavigationDrawer(
            drawerContent = {
                ModalDrawerSheet {
                    screens.forEach { screen ->
                        NavigationDrawerItem(
                            label = { Text(text = stringResource(screen.resourceId)) },
                            selected = screen == navigationState.topLevelRoute,
                            onClick = {
                                innerNavigator.navigate(screen)
                                if (screen.router != Screens.History.router) {
                                    checkedIds.clear()
                                }
                            },
                            icon = {
                                TabIcon(
                                    screen = screen,
                                    selected = screen == navigationState.topLevelRoute,
                                    unreadSessions = unreadSessions
                                )
                            }
                        )
                    }
                }
            }
        ) {
            Scaffold(
                bottomBar = {
                    if (isEditing) {

                        // A wrapping Box keeps the toolbar sized by its content; fillMaxWidth directly on
                        // the toolbar would force minWidth to the screen width and crash its internal
                        // measure pass
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            HorizontalFloatingToolbar(
                                expanded = true,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                floatingActionButton = {
                                    FloatingActionButton(
                                        onClick = {
                                            haptics?.tap()
                                            onRequestDelete()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.delete)
                                        )
                                    }
                                }
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics?.tap()
                                        onRequestShare()
                                    },
                                    enabled = checkedIds.size <= 1
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.share)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics?.tap()
                                        onRequestPrint()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Print,
                                        contentDescription = stringResource(R.string.print)
                                    )
                                }
                                IconButton(
                                    onClick = { navigator.navigate(com.melendez.caelum.ui.screens.Screens.DRP()) },
                                    enabled = checkedIds.size <= 1
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.edit)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val favourite =
                                            if (checkedIds.isEmpty()) !isFavorite else hasUnfavourite
                                        haptics?.toggle(favourite)
                                        if (checkedIds.isEmpty()) {
                                            targetExamId?.let { onToggleFavorite(it) }
                                        } else {
                                            onToggleFavorites(hasUnfavourite)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (checkedIds.isEmpty()) {
                                            if (!isFavorite) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite
                                        } else {
                                            if (hasUnfavourite) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite
                                        },
                                        contentDescription = stringResource(
                                            if (checkedIds.isEmpty()) {
                                                if (isFavorite) R.string.remove_favourite else R.string.add_favourite
                                            } else {
                                                if (hasUnfavourite) R.string.add_favourite else R.string.remove_favourite
                                            }
                                        )
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (!isEditing && navigationState.topLevelRoute != Screens.Prophets) {
                        FloatingActionButtonMenu(
                            expanded = fabMenuExpanded,
                            button = {
                                LargeFloatingActionButton(
                                    onClick = {
                                        haptics?.tap()
                                        fabMenuExpanded = !fabMenuExpanded
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (fabMenuExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.add)
                                    )
                                }
                            }
                        ) {
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    fabMenuExpanded = false
                                    navigator.navigate(com.melendez.caelum.ui.screens.Screens.DRP())
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null
                                    )
                                },
                                text = { Text(text = stringResource(R.string.add)) }
                            )
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    fabMenuExpanded = false
                                    navigator.navigate(com.melendez.caelum.ui.screens.Screens.Prophets())
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SmartToy,
                                        contentDescription = null
                                    )
                                },
                                text = { Text(text = stringResource(R.string.prophets)) }
                            )
                        }
                    }
                }
            ) { paddings ->
                Crossfade(
                    targetState = navigationState.topLevelRoute,
                    animationSpec = motionScheme.defaultEffectsSpec(),
                    label = "InnerTabTransition"
                ) { screen ->
                    when (screen) {
                        Screens.Home -> Home(paddingValues = paddings)
                        Screens.History -> SecureScreen(enabled = historySecure) {
                            AppLockGate(
                                biometricLockEnabled = historyProtected,
                                onCancel = { navigator.goBack() },
                            ) {
                                History(
                                    paddingValues = paddings,
                                    navigator = navigator,
                                    checkedIds = checkedIds
                                )
                            }
                        }

                        Screens.Prophets -> Prophets(
                            navigator = navigator,
                            onBack = { innerNavigator.goBack() },
                            contentPadding = paddings,
                            showBackButton = false
                        )

                        Screens.Me -> Me(
                            navigator = navigator,
                            paddingValues = paddings
                        )
                    }
                }
            }
        }
    }
}


/**
 * One navigation bar icon, badged with the number of conversations holding an unread reply. Only the
 * assistant tab carries a badge, so the other tabs keep the plain icon.
 */
@Composable
private fun TabIcon(screen: Screens, selected: Boolean, unreadSessions: Int) {
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) screen.iconSelected else screen.iconUnelected,
            contentDescription = stringResource(screen.resourceId)
        )
    }
    if (screen == Screens.Prophets) {
        BadgedBox(badge = { UnreadBadge(unreadSessions) }) { icon() }
    } else {
        icon()
    }
}

@Preview(device = "id:pixel_10_pro")
@Composable
private fun MainScreen_Preview() {
    val screens = listOf(Screens.Home, Screens.History, Screens.Prophets, Screens.Me)
    val navigationState = rememberNavigationState(
        startRoute = Screens.Home,
        topLevelRoutes = screens.toSet()
    )
    MainScreen(navigator = remember { Navigator(navigationState) })
}
