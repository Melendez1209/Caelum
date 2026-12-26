package com.melendez.caelum.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.PreferenceDropdown
import com.melendez.caelum.ui.components.PreferenceSubtitle
import com.melendez.caelum.ui.components.PreferenceSwitch
import com.melendez.caelum.ui.components.SharedTopBar
import com.melendez.caelum.ui.components.generalsets.RegionField
import com.melendez.caelum.ui.components.generalsets.SubjectSelector
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.Screens
import com.melendez.caelum.util.llm.StudentGrade
import com.melendez.caelum.util.settings.Identity
import com.melendez.caelum.util.settings.PreferenceUtil
import com.melendez.caelum.util.settings.toSubjectKeySet

@Composable
fun General(navigator: Navigator) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenType = LocalScreenType.current
    Column {
        SharedTopBar(
            title = stringResource(R.string.general_settings),
            screenType = screenType,
            navController = navigator,
            scrollBehavior = scrollBehavior
        )
        General_Content(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        )
    }
}

@Composable
fun General_Content(modifier: Modifier) {
    val preferenceUtil: PreferenceUtil = viewModel()
    val settings = preferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null).value

    val identity = settings?.identity ?: Identity.NONE
    val grade = settings?.grade ?: 0
    val selectedSubjects = (settings?.selectedSubjects ?: "").toSubjectKeySet()

    LazyColumn(modifier = modifier) {
        item { PreferenceSubtitle(text = stringResource(R.string.user_type)) }
        item {
            PreferenceDropdown(
                title = stringResource(R.string.identity),
                modifier = Modifier.padding(horizontal = 16.dp),
                options = listOf(
                    stringResource(R.string.student),
                    stringResource(R.string.teacher),
                    stringResource(R.string.parent),
                ),
                selectedIndex = identity - Identity.STUDENT,
                onSelected = { index ->
                    preferenceUtil.updateIdentity(Identity.STUDENT + index)
                },
            )
        }

        item {
            PreferenceDropdown(
                title = stringResource(R.string.grade),
                modifier = Modifier.padding(horizontal = 16.dp),
                options = StudentGrade.ALL.map { stringResource(StudentGrade.label(it)) },
                selectedIndex = StudentGrade.ALL.indexOf(grade),
                onSelected = { index ->
                    preferenceUtil.updateGrade(StudentGrade.ALL[index])
                },
            )
        }

        item { PreferenceSubtitle(text = stringResource(R.string.region)) }
        item {
            RegionField(
                state = preferenceUtil.regionState,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item { PreferenceSubtitle(text = stringResource(R.string.subjects)) }
        item {
            SubjectSelector(
                modifier = Modifier.padding(horizontal = 16.dp),
                selected = selectedSubjects,
                onToggle = { key ->
                    preferenceUtil.updateSelectedSubjects(
                        if (key in selectedSubjects) selectedSubjects - key
                        else selectedSubjects + key
                    )
                }
            )
        }

        item { PreferenceSubtitle(text = stringResource(R.string.settings_notifications)) }
        item {
            val pushEnabled = settings?.pushNotificationEnabled ?: true
            PreferenceSwitch(
                title = stringResource(id = R.string.settings_push_notifications),
                description = stringResource(id = R.string.settings_push_notifications_desc),
                icon = Icons.Rounded.NotificationsActive,
                isChecked = pushEnabled,
                onClick = { preferenceUtil.setPushNotificationEnabled(!pushEnabled) }
            )
        }
    }
}

@Preview(device = "id:pixel_9_pro")
@Composable
private fun GeneralPreview() {
    val navigationState = remember {
        com.melendez.caelum.ui.navigation.NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    General(navigator = Navigator(navigationState))
}
