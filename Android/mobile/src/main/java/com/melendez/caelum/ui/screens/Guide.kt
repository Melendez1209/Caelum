package com.melendez.caelum.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.Haptics.select
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.generalsets.RegionField
import com.melendez.caelum.ui.components.generalsets.SubjectSelector
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.settings.LlmProviderEditor
import com.melendez.caelum.util.llm.StudentGrade
import com.melendez.caelum.util.settings.Identity
import com.melendez.caelum.util.settings.PreferenceUtil
import kotlinx.coroutines.launch

@Composable
fun Guide(navigator: Navigator) {
    var selectedIdentity by remember { mutableIntStateOf(Identity.STUDENT) }
    var selectedGrade by remember { mutableIntStateOf(StudentGrade.NONE) }
    var region by remember { mutableStateOf("") }
    val selectedSubjects = remember { mutableStateOf(setOf<String>()) }
    val preferenceUtil: PreferenceUtil = viewModel()

    val pagerState = rememberPagerState { 5 }
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberEnabledHaptics()
    var showEditor by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.onboarding_welcome),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.onboarding_description),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.slogan),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            when (page) {
                0 -> IdentitySelection(
                    selected = selectedIdentity,
                    onIdentitySelected = { identity -> selectedIdentity = identity }
                )

                1 -> RegionSelection { selectedRegion -> region = selectedRegion }

                2 -> SubjectSelection(selectedSubjects)

                3 -> GradeSelection(selected = selectedGrade) { selectedGrade = it }

                4 -> AiAssistantIntro(onAddProvider = { showEditor = true })
            }
        }

        // Page indicator
        PagerIndicator(
            currentPage = pagerState.currentPage,
            pageCount = 5,
            modifier = Modifier.padding(16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = {
                    haptics?.tap()
                    if (pagerState.currentPage > 0) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    } else {
                        // Skip the welcome screen and set  `isFirstLogin` to `false`
                        preferenceUtil.setFirstLogin(false)
                        persistOnboarding(
                            preferenceUtil,
                            selectedIdentity,
                            selectedGrade,
                            region,
                            selectedSubjects.value
                        )
                        navigator.navigate(Screens.Main)
                    }
                }
            ) {
                Text(
                    text = if (pagerState.currentPage == 0) stringResource(R.string.skip) else stringResource(
                        R.string.back
                    )
                )
            }

            Button(
                onClick = {
                    haptics?.tap()
                    if (pagerState.currentPage < 4) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    } else {
                        //  Complete the onboarding process and set `isFirstLogin` to `false`
                        preferenceUtil.setFirstLogin(false)
                        persistOnboarding(
                            preferenceUtil,
                            selectedIdentity,
                            selectedGrade,
                            region,
                            selectedSubjects.value
                        )
                        navigator.navigate(Screens.Main)
                    }
                }
            ) {
                Text(
                    text = if (pagerState.currentPage == 4) stringResource(R.string.get_started) else stringResource(
                        R.string.next
                    )
                )
            }
        }
    }

    if (showEditor) {
        LlmProviderEditor(onDismiss = { showEditor = false })
    }
}

@Composable
fun PagerIndicator(
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.motionScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(pageCount) { iteration ->
            val isSelected = currentPage == iteration
            val width by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 10.dp,
                animationSpec = motionScheme.defaultSpatialSpec(),
                label = "Pager indicator width"
            )
            val color by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
                animationSpec = motionScheme.defaultEffectsSpec(),
                label = "Pager indicator colour"
            )

            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .size(width = width, height = 10.dp)
                    .background(color = color, shape = CircleShape)
            )
        }
    }
}

@Composable
fun IdentitySelection(
    selected: Int,
    onIdentitySelected: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.onboarding_identity),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            val identityOptions = listOf(
                Identity.STUDENT to R.string.student,
                Identity.TEACHER to R.string.teacher,
                Identity.PARENT to R.string.parent,
            )
            identityOptions.forEach { (constant, textRes) ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected == constant,
                                onClick = { onIdentitySelected(constant) },
                            )
                            .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selected == constant,
                        onClick = { onIdentitySelected(constant) },
                    )
                    Text(
                        text = stringResource(textRes),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RegionSelection(onRegionSelected: (String) -> Unit) {
    var region by remember { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.onboarding_region),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            RegionField(
                value = region,
                onValueChange = {
                    region = it
                    onRegionSelected(it)
                }
            )
        }
    }
}

@Composable
fun SubjectSelection(selectedSubjects: androidx.compose.runtime.MutableState<Set<String>>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.onboarding_subjects),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            SubjectSelector(
                selected = selectedSubjects.value,
                onToggle = { key ->
                    selectedSubjects.value =
                        if (selectedSubjects.value.contains(key)) {
                            selectedSubjects.value - key
                        } else {
                            selectedSubjects.value + key
                        }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeSelection(
    selected: Int,
    onGradeSelected: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.onboarding_grade),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            var expanded by remember { mutableStateOf(false) }
            val haptics = rememberEnabledHaptics()
            val label =
                if (selected == StudentGrade.NONE) {
                    stringResource(R.string.grade_none)
                } else {
                    stringResource(StudentGrade.label(selected))
                }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(text = stringResource(R.string.grade)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .menuAnchor(
                                ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true,
                            )
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    StudentGrade.ALL.forEach { grade ->
                        DropdownMenuItem(
                            text = {
                                Text(text = stringResource(StudentGrade.label(grade)))
                            },
                            onClick = {
                                haptics?.select()
                                onGradeSelected(grade)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiAssistantIntro(onAddProvider: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.llm_intro_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = stringResource(R.string.llm_intro_desc),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            FilledTonalButton(onClick = onAddProvider) {
                Text(text = stringResource(R.string.llm_add_provider))
            }
        }
    }
}

private fun persistOnboarding(
    preferenceUtil: PreferenceUtil,
    identity: Int,
    grade: Int,
    region: String,
    selectedSubjects: Set<String>
) {
    preferenceUtil.updateIdentity(identity)
    preferenceUtil.updateGrade(grade)
    preferenceUtil.updateRegion(region)
    preferenceUtil.updateSelectedSubjects(selectedSubjects)
}