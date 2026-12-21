package com.melendez.caelum.ui.screens.add

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollField
import androidx.compose.material3.ScrollFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberScrollFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.data.entity.Exam
import com.melendez.caelum.ui.components.Haptics.confirm
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.Screens
import com.melendez.caelum.ui.viewmodel.ExamViewModel
import com.melendez.caelum.util.COMPULSORY_SUBJECT_COUNT
import com.melendez.caelum.util.DEFAULT_FULL_MARK
import com.melendez.caelum.util.ScoreInput
import com.melendez.caelum.util.ScoreValidation
import com.melendez.caelum.util.ScreenType
import com.melendez.caelum.util.buildExamScores
import com.melendez.caelum.util.defaultExamName
import com.melendez.caelum.util.defaultScoreInputs
import com.melendez.caelum.util.formatScoreInput
import com.melendez.caelum.util.parseScoreOrNull
import com.melendez.caelum.util.processScoreInput
import com.melendez.caelum.util.scoreHalfAllowed
import com.melendez.caelum.util.scoreHalfPart
import com.melendez.caelum.util.scoreIntegerCount
import com.melendez.caelum.util.scoreIntegerPart
import com.melendez.caelum.util.scoreValueOf
import com.melendez.caelum.util.settings.PreferenceUtil
import com.melendez.caelum.util.settings.examSubjectKeys
import com.melendez.caelum.util.settings.subjectKeyToStringResource
import com.melendez.caelum.util.settings.toSubjectKeySet
import com.melendez.caelum.util.sliderSteps
import com.melendez.caelum.util.sliderValue
import com.melendez.caelum.util.snappedScore
import com.melendez.caelum.util.validateScoreInputs
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.text.lerp as lerpTextStyle

private val NUMBER_PATTERN = Regex("^\\d*\\.?\\d*$")

// Applies the score input rules before text reaches the field state
private val scoreInputTransformation = InputTransformation {
    val proposed = asCharSequence().toString()
    if (proposed.isNotEmpty() && !proposed.matches(NUMBER_PATTERN)) {
        revertAllChanges()
        return@InputTransformation
    }
    val isRemovingDecimalFive = originalText.endsWith(".5") && proposed.endsWith(".")
    val transformed = if (isRemovingDecimalFive) {
        proposed.dropLast(1)
    } else {
        processScoreInput(proposed)
    }
    if (transformed != proposed) {
        replace(0, length, transformed)
        placeCursorAtEnd()
    }
}

/**
 * Persists the ten score rows across rotation and process death. The rows are flattened to
 * `[subjectKey, checked, mark, fullMark]` quarters because a plain `List<ScoreInput>` cannot be
 * written to a `Bundle` by the default saver.
 */
private val scoreInputsSaver = listSaver<List<ScoreInput>, String>(
    save = { inputs ->
        inputs.flatMap { (val subjectKey, val checked, val mark, val fullMark) ->
            listOf(subjectKey, checked.toString(), mark, fullMark)
        }
    },
    restore = { flat ->
        flat.chunked(4)
            .filter { it.size == 4 }
            .map {
                ScoreInput(
                    subjectKey = it[0],
                    checked = it[1].toBoolean(),
                    mark = it[2],
                    fullMark = it[3]
                )
            }
    }
)

@Composable
fun Inputting(
    navigator: Navigator,
    startDate: Long = 0L,
    endDate: Long = 0L,
    examId: Long = 0L
) {
    val viewModel: ExamViewModel = viewModel()
    val preferenceUtil: PreferenceUtil = viewModel()
    val coroutineScope = rememberCoroutineScope()
    val screenType = LocalScreenType.current

    val settings by preferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null)

    var showingDialog by remember { mutableStateOf(false) }
    val examNameState = rememberTextFieldState()
    var scoreInputs by rememberSaveable(stateSaver = scoreInputsSaver) {
        mutableStateOf(defaultScoreInputs(emptySet()))
    }
    var isSaving by remember { mutableStateOf(false) }
    var validation by remember { mutableStateOf(ScoreValidation.VALID) }
    var subjectsApplied by rememberSaveable { mutableStateOf(false) }

    // Editing reuses this route, so the stored exam pre-fills the form the first time it arrives
    val existingExam by remember(examId) {
        if (examId != 0L) viewModel.examWithScores(examId) else emptyFlow()
    }.collectAsStateWithLifecycle(initialValue = null)
    var prefilled by rememberSaveable { mutableStateOf(false) }

    // Fill the form exactly once: the initial `null` is only the collection placeholder, and a
    // second emission after an edit must not clobber what the user has already typed
    LaunchedEffect(existingExam, examId) {
        val loaded = existingExam
        if (examId == 0L || prefilled || loaded == null) return@LaunchedEffect
        prefilled = true
        examNameState.setTextAndPlaceCursorAtEnd(loaded.exam.name)
        scoreInputs = examSubjectKeys.mapIndexed { index, key ->
            val stored = loaded.scores.firstOrNull { it.subjectKey == key }
            ScoreInput(
                subjectKey = key,
                // The compulsory subjects are always ticked; optional ones are ticked only when
                // they already carry a score
                checked = index < COMPULSORY_SUBJECT_COUNT || stored != null,
                mark = stored?.mark?.let { formatScoreInput(it.toString()) }.orEmpty(),
                fullMark = stored?.fullMark?.let { formatScoreInput(it.toString()) }
                    ?: DEFAULT_FULL_MARK
            )
        }
    }

    // The settings row reaches Room after the first composition, so the student's subject
    // selection is applied the moment it arrives - and only once. An edit is filled from the
    // stored exam instead, and a mark the user has already typed is never overwritten
    LaunchedEffect(settings, examId) {
        val stored = settings ?: return@LaunchedEffect
        if (examId != 0L || subjectsApplied) return@LaunchedEffect
        if (scoreInputs.any { it.mark.isNotBlank() }) return@LaunchedEffect
        subjectsApplied = true
        scoreInputs = defaultScoreInputs(stored.selectedSubjects.toSubjectKeySet())
    }

    val haptics = rememberEnabledHaptics()

    fun save() {
        val result = validateScoreInputs(scoreInputs)
        if (result != ScoreValidation.VALID) {
            validation = result
            return
        }
        validation = ScoreValidation.VALID
        haptics?.confirm()
        isSaving = true
        coroutineScope.launch {
            val exam = Exam(
                id = examId,
                name = examNameState.text.toString().ifEmpty { defaultExamName(startDate) },
                startDate = startDate,
                endDate = endDate,
                createdAt = existingExam?.exam?.createdAt ?: System.currentTimeMillis()
            )
            val scores = buildExamScores(examId, scoreInputs)
            if (examId == 0L) {
                viewModel.insertExam(exam, scores)
            } else {
                viewModel.updateExam(exam, scores)
            }
            isSaving = false
            // The date picker sits underneath this screen, so both the creates and the edit flow need two steps to land back where they started
            navigator.goBack()
            navigator.goBack()
        }
    }

    if (showingDialog) {
        ExamNameDialog(
            state = examNameState,
            onDismiss = { showingDialog = false },
            onDiscard = {
                examNameState.clearText()
                showingDialog = false
            }
        )
    }

    val isBusy = isSaving || (examId != 0L && existingExam == null)
    val onScoreInputsChange: (List<ScoreInput>) -> Unit = { updated ->
        scoreInputs = updated
        validation = ScoreValidation.VALID
    }

    when (screenType) {
        ScreenType.Compact -> Inputting_Compact(
            navigator = navigator,
            onShowingChange = { showingDialog = it },
            examName = examNameState.text.toString(),
            scoreInputs = scoreInputs,
            onScoreInputsChange = onScoreInputsChange,
            onSave = ::save,
            isBusy = isBusy,
            validation = validation
        )

        ScreenType.Medium -> Inputting_Medium(
            navigator = navigator,
            onShowingChange = { showingDialog = it },
            examName = examNameState.text.toString(),
            scoreInputs = scoreInputs,
            onScoreInputsChange = onScoreInputsChange,
            onSave = ::save,
            isBusy = isBusy,
            validation = validation
        )

        ScreenType.Expanded -> Inputting_Expanded(
            navigator = navigator,
            onShowingChange = { showingDialog = it },
            examName = examNameState.text.toString(),
            scoreInputs = scoreInputs,
            onScoreInputsChange = onScoreInputsChange,
            onSave = ::save,
            isBusy = isBusy,
            validation = validation
        )
    }
}

@Composable
private fun ExamNameDialog(
    state: TextFieldState,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                enabled = state.text.isNotEmpty(),
                onClick = onDismiss
            ) {
                Text(stringResource(R.string.reserve))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDiscard) {
                Text(stringResource(R.string.discard))
            }
        },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.name_this)
            )
        },
        title = {
            Text(text = stringResource(R.string.name_this))
        },
        text = {
            OutlinedTextField(
                state = state,
                lineLimits = TextFieldLineLimits.SingleLine,
                label = { Text(text = stringResource(R.string.exam_name)) }
            )
        }
    )
}

@Composable
private fun ExamNameButton(examName: String, onShowingChange: (Boolean) -> Unit) {
    TextButton(onClick = { onShowingChange(true) }) {
        Text(
            text = examName.ifEmpty { stringResource(R.string.exam) + 0 },
            style = MaterialTheme.typography.headlineSmall
        )
    }
}

@Composable
private fun BackButton(navigator: Navigator) {
    val haptics = rememberEnabledHaptics()
    IconButton(
        onClick = {
            haptics?.tap()
            navigator.goBack()
        }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.back)
        )
    }
}

@Composable
private fun SaveButton(onSave: () -> Unit, isBusy: Boolean) {
    IconButton(onClick = onSave, enabled = !isBusy) {
        Icon(
            imageVector = Icons.Rounded.Done,
            contentDescription = stringResource(R.string.done)
        )
    }
}

/** Loading/saving feedback plus the reason a save was refused, shared by all three layouts. */
@Composable
private fun InputtingStatus(isBusy: Boolean, validation: ScoreValidation) {
    if (isBusy) {
        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
    if (validation != ScoreValidation.VALID) {
        Text(
            text = stringResource(
                if (validation == ScoreValidation.NO_MARK_ENTERED) {
                    R.string.no_mark_entered
                } else {
                    R.string.mark_exceeds_full
                }
            ),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun Inputting_Compact(
    navigator: Navigator,
    onShowingChange: (Boolean) -> Unit,
    examName: String,
    scoreInputs: List<ScoreInput>,
    onScoreInputsChange: (List<ScoreInput>) -> Unit,
    onSave: () -> Unit,
    isBusy: Boolean,
    validation: ScoreValidation
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column {
        MediumFlexibleTopAppBar(
            title = { ExamNameButton(examName, onShowingChange) },
            navigationIcon = { BackButton(navigator) },
            actions = { SaveButton(onSave, isBusy) },
            scrollBehavior = scrollBehavior
        )
        InputtingStatus(isBusy, validation)
        Inputting_Content(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .fillMaxSize(),
            scoreInputs = scoreInputs,
            onScoreInputsChange = onScoreInputsChange
        )
    }
}

@Composable
private fun Inputting_Medium(
    navigator: Navigator,
    onShowingChange: (Boolean) -> Unit,
    examName: String,
    scoreInputs: List<ScoreInput>,
    onScoreInputsChange: (List<ScoreInput>) -> Unit,
    onSave: () -> Unit,
    isBusy: Boolean,
    validation: ScoreValidation
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column {
        MediumTopAppBar(
            title = { ExamNameButton(examName, onShowingChange) },
            navigationIcon = { BackButton(navigator) },
            actions = { SaveButton(onSave, isBusy) },
            scrollBehavior = scrollBehavior
        )
        InputtingStatus(isBusy, validation)
        Inputting_Content(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .fillMaxSize(),
            scoreInputs = scoreInputs,
            onScoreInputsChange = onScoreInputsChange
        )
    }
}

@Composable
private fun Inputting_Expanded(
    navigator: Navigator,
    onShowingChange: (Boolean) -> Unit,
    examName: String,
    scoreInputs: List<ScoreInput>,
    onScoreInputsChange: (List<ScoreInput>) -> Unit,
    onSave: () -> Unit,
    isBusy: Boolean,
    validation: ScoreValidation
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column {
        LargeTopAppBar(
            title = { ExamNameButton(examName, onShowingChange) },
            navigationIcon = { BackButton(navigator) },
            actions = { SaveButton(onSave, isBusy) },
            scrollBehavior = scrollBehavior
        )
        InputtingStatus(isBusy, validation)
        Inputting_Content(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .fillMaxSize(),
            scoreInputs = scoreInputs,
            onScoreInputsChange = onScoreInputsChange
        )
    }
}

@Composable
private fun Inputting_Content(
    modifier: Modifier,
    scoreInputs: List<ScoreInput>,
    onScoreInputsChange: (List<ScoreInput>) -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(320.dp),
            modifier = modifier.padding(horizontal = 12.dp),
            verticalItemSpacing = 12.dp,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            scoreInputs.forEachIndexed { index, input ->
                item(key = input.subjectKey) {
                    Subject_Card(
                        subject = stringResource(subjectKeyToStringResource(input.subjectKey)),
                        check = index >= COMPULSORY_SUBJECT_COUNT,
                        input = input,
                        onInputChange = { updated ->
                            onScoreInputsChange(
                                scoreInputs.toMutableList().also { it[index] = updated }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun Subject_Card(
    subject: String,
    check: Boolean,
    input: ScoreInput,
    onInputChange: (ScoreInput) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var scrollMode by rememberSaveable { mutableStateOf(false) }

    Card(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(
                space = 8.dp,
                alignment = Alignment.CenterHorizontally
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (check) {
                Checkbox(
                    checked = input.checked,
                    onCheckedChange = { onInputChange(input.copy(checked = it)) }
                )
            }
            Text(
                text = subject,
                style = MaterialTheme.typography.titleLarge
            )
            if (scrollMode) {
                Spacer(modifier = Modifier.weight(1f))
            } else {
                val steps = sliderSteps(input.fullMark)
                val sliderState = remember(steps) { SliderState(steps = steps) }
                sliderState.value = sliderValue(input.mark, input.fullMark)
                Slider(
                    state = sliderState,
                    onValueChange = {
                        onInputChange(input.copy(mark = snappedScore(it, input.fullMark)))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .align(Alignment.CenterVertically),
                    enabled = input.checked && input.fullMark.isNotEmpty()
                )
            }
            FilledTonalIconButton(onClick = { scrollMode = !scrollMode }) {
                Icon(
                    imageVector = if (scrollMode) {
                        Icons.Rounded.Keyboard
                    } else {
                        Icons.Rounded.SwapVert
                    },
                    contentDescription = stringResource(
                        if (scrollMode) R.string.keyboard_input else R.string.scroll_input
                    )
                )
            }
        }
        AnimatedVisibility(
            visible = scrollMode,
            enter = expandVertically(tween(240)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(160))
        ) {
            ScoreWheels(input = input, onInputChange = onInputChange)
        }
        Row(modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 6.dp)) {
            AnimatedVisibility(
                visible = !scrollMode,
                enter = expandHorizontally(tween(240), expandFrom = Alignment.Start) +
                        fadeIn(tween(200)),
                exit = shrinkHorizontally(tween(200), shrinkTowards = Alignment.Start) +
                        fadeOut(tween(160))
            ) {
                ScoreTextField(
                    value = input.mark,
                    onValueChange = { proposed ->
                        processScoreFieldChange(input.mark, proposed)?.let {
                            onInputChange(input.copy(mark = it))
                        }
                    },
                    label = stringResource(R.string.mark),
                    placeholder = DEFAULT_FULL_MARK,
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    enabled = input.checked,
                    onClear = { onInputChange(input.copy(mark = "")) },
                    onNext = { focusManager.moveFocus(FocusDirection.Right) },
                    isError = isMarkAboveFullMark(input.mark, input.fullMark)
                )
            }
            ScoreTextField(
                value = input.fullMark,
                onValueChange = { proposed ->
                    processScoreFieldChange(input.fullMark, proposed)?.let {
                        onInputChange(input.copy(fullMark = it))
                    }
                },
                label = stringResource(R.string.full_mark),
                placeholder = DEFAULT_FULL_MARK,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 3.dp, vertical = 6.dp),
                enabled = input.checked,
                onClear = { onInputChange(input.copy(fullMark = "")) },
                onNext = { focusManager.moveFocus(FocusDirection.Next) }
            )
        }
    }
}

/**
 * The scrollable alternative to the mark text field: one wheel for the whole-mark part and a
 * narrow one for the half point, so a 150-mark subject needs 151 stops instead of 301. The full
 * mark field lives in the card's shared row, so it can take the whole width while this is hidden.
 */
@Composable
private fun ScoreWheels(
    input: ScoreInput,
    onInputChange: (ScoreInput) -> Unit
) {
    val notEntered = stringResource(R.string.not_entered)
    val integerCount = scoreIntegerCount(input.fullMark).coerceAtLeast(1)
    val integerState = rememberScrollFieldState(
        itemCount = integerCount,
        index = remember(input.subjectKey) {
            scoreIntegerPart(input.mark).coerceIn(0, integerCount - 1)
        }
    )
    val fractionState = rememberScrollFieldState(
        itemCount = 2,
        index = remember(input.subjectKey) { scoreHalfPart(input.mark) }
    )

    val halfAllowed = scoreHalfAllowed(integerState.selectedOption, input.fullMark)
    val currentInput by rememberUpdatedState(input)

    // Commit the wheels only once they settle. Writing the mark on every page crossing makes the
    // sync effect below race the fling with a stale value, which is what made the wheel flicker
    LaunchedEffect(integerState, fractionState) {
        snapshotFlow { integerState.selectedOption to fractionState.selectedOption }
            .collectLatest { [integer, half] ->
                snapshotFlow { integerState.isScrollInProgress || fractionState.isScrollInProgress }.first { !it }
                val latest = currentInput
                val pristine = latest.mark.isBlank() && integer == 0 && half == 0
                if (pristine) return@collectLatest
                val next = scoreValueOf(integer, half)
                if (next != latest.mark) onInputChange(latest.copy(mark = next))
            }
    }

    // Marks typed in the other mode, or loaded when editing, move both wheels. While a wheel is
    // being flung the pager owns the position, so requesting a page here would fight the fling
    LaunchedEffect(currentInput.mark, integerCount) {
        if (integerState.isScrollInProgress) return@LaunchedEffect
        val integer = scoreIntegerPart(currentInput.mark).coerceIn(0, integerCount - 1)
        val half = scoreHalfPart(currentInput.mark)
        if (integerState.selectedOption != integer) integerState.selectedOption = integer
        if (fractionState.selectedOption != half) fractionState.selectedOption = half
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScrollField(
            state = integerState,
            contentDescription = stringResource(
                R.string.scroll_integer_description,
                input.fullMark.ifBlank { DEFAULT_FULL_MARK }
            ),
            modifier = Modifier
                .weight(1f)
                .height(ScrollFieldDefaults.ScrollFieldHeight),
            enabled = input.checked && integerCount > 1,
            fieldAccessibilityDescription = { index ->
                if (index == 0 && input.mark.isBlank()) notEntered else index.toString()
            },
            flingBehavior = ScrollFieldDefaults.flingBehavior(
                state = integerState,
                maxFlingItems = 30
            ),
            field = { index, selected, enabled ->
                ScoreWheelText(
                    text = if (index == 0 && input.mark.isBlank()) "—" else index.toString(),
                    selected = selected,
                    enabled = enabled
                )
            }
        )
        Text(
            text = ".",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        ScrollField(
            state = fractionState,
            contentDescription = stringResource(R.string.scroll_fraction_description),
            modifier = Modifier
                .width(72.dp)
                .height(ScrollFieldDefaults.ScrollFieldHeight),
            enabled = input.checked && halfAllowed,
            fieldAccessibilityDescription = { index -> if (index == 1) "5" else "0" },
            flingBehavior = ScrollFieldDefaults.flingBehavior(
                state = fractionState,
                maxFlingItems = 1
            ),
            field = { index, selected, enabled ->
                val blank = input.mark.isBlank() && fractionState.selectedOption == 0
                ScoreWheelText(
                    text = when {
                        blank && index == 0 -> "—"
                        index == 1 -> "5"
                        else -> "0"
                    },
                    selected = selected,
                    enabled = enabled
                )
            }
        )
    }
}

/** One number in a [ScrollField], animated between the unselected and selected typography. */
@Composable
private fun ScoreWheelText(text: String, selected: Boolean, enabled: Boolean) {
    val selection by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = ScrollFieldDefaults.selectionAnimationSpec
    )
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.outline
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    val selectedColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    }
    Text(
        text = text,
        style = lerpTextStyle(
            MaterialTheme.typography.displaySmall,
            MaterialTheme.typography.displayMedium,
            selection
        ),
        color = lerpColor(contentColor, selectedColor, selection)
    )
}

/**
 * Applies the score field rules to a proposed edit, returning `null` when the edit must be
 * rejected. Deleting the auto-completed `.5` falls back to the bare dot so half points can be
 * typed naturally.
 */
private fun processScoreFieldChange(current: String, proposed: String): String? {
    if (proposed.isNotEmpty() && !NUMBER_PATTERN.matches(proposed)) return null
    val isRemovingDecimalFive = current.endsWith(".5") && proposed.endsWith(".")
    return if (isRemovingDecimalFive) proposed.dropLast(1) else processScoreInput(proposed)
}

/** Whether a typed mark cannot be saved against its full mark, e.g. `90` out of `50`. */
private fun isMarkAboveFullMark(mark: String, fullMark: String): Boolean {
    if (mark.isBlank() || fullMark.isBlank()) return false
    val markValue = parseScoreOrNull(mark) ?: return false
    val fullValue = parseScoreOrNull(fullMark) ?: return false
    return markValue > fullValue
}

@Composable
private fun ScoreTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier,
    enabled: Boolean,
    onClear: () -> Unit,
    onNext: () -> Unit,
    isError: Boolean = false
) {
    val state = rememberTextFieldState(
        initialText = value,
        onTextChanged = { text ->
            if (text.toString() != value) onValueChange(text.toString())
        }
    )
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    OutlinedTextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        trailingIcon = {
            IconButton(onClick = onClear, enabled = state.text.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.clear)
                )
            }
        },
        isError = isError,
        inputTransformation = scoreInputTransformation,
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Next,
            keyboardType = KeyboardType.Decimal
        ),
        onKeyboardAction = { onNext() },
        lineLimits = TextFieldLineLimits.SingleLine
    )
}

@Preview(device = "id:pixel_10_pro")
@Composable
private fun Subject_Card_Preview() {
    Subject_Card(
        subject = "Subject",
        check = true,
        input = ScoreInput(subjectKey = "physics"),
        onInputChange = {}
    )
}

@Preview(device = "id:pixel_10_pro")
@Composable
private fun ScoreWheels_Preview() {
    Card(modifier = Modifier.padding(16.dp)) {
        ScoreWheels(
            input = ScoreInput(subjectKey = "physics", mark = "98.5"),
            onInputChange = {}
        )
    }
}

@Preview(device = "id:pixel_10_pro")
@Composable
private fun Inputting_Preview() {
    val navigationState = remember {
        com.melendez.caelum.ui.navigation.NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    Inputting(navigator = Navigator(navigationState))
}
