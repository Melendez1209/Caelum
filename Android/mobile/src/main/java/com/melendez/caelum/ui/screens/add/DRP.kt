package com.melendez.caelum.ui.screens.add

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.Haptics.confirm
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.Screens

@Composable
fun DRP(
    navigator: Navigator,
    examId: Long = 0L,
    startDate: Long = 0L,
    endDate: Long = 0L
) {

    // Re-dating an existing exam preselects the range it already covers
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = startDate.takeIf { it > 0L },
        initialSelectedEndDateMillis = endDate.takeIf { it > 0L }
    )
    val haptics = rememberEnabledHaptics()

    var showingDialog by remember { mutableStateOf(false) }

    if (showingDialog) {
        AlertDialog(
            onDismissRequest = {
                showingDialog = false
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics?.confirm()
                        showingDialog = false
                        //TODO: Save incomplete content
                        navigator.goBack()
                    }
                ) {
                    Text(stringResource(R.string.reserve))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        haptics?.tap()
                        showingDialog = false
                        navigator.goBack()
                    }
                ) {
                    Text(stringResource(R.string.discard))
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Adjust,
                    contentDescription = stringResource(id = R.string.back)
                )
            },
            title = {
                Text(text = stringResource(id = R.string.back))
            },
            text = {
                Text(text = stringResource(R.string.discard_sum))
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(text = stringResource(R.string.exam_dates)) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.selectedStartDateMillis != null) {
                            showingDialog = true
                        } else {
                            haptics?.tap()
                            navigator.goBack()
                        }
                    }) {
                        Icon(
                            imageVector = if (state.selectedStartDateMillis != null) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cancel)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            navigator.navigate(
                                Screens.Inputting(
                                    startDate = state.selectedStartDateMillis ?: 0L,
                                    endDate = state.selectedEndDateMillis ?: 0L,
                                    examId = examId
                                )
                            )
                        },
                        enabled = state.selectedEndDateMillis != null
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = stringResource(R.string.next)
                        )
                    }
                }
            )
        }) { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            DateRangePicker(state = state, modifier = Modifier.fillMaxSize())
        }
    }
    // Only intercept back while there is a range to confirm. When nothing is selected the page
    // leaves the gesture to NavDisplay, so the pop transition stays predictive
    BackHandler(enabled = state.selectedStartDateMillis != null) {
        showingDialog = true
    }
}

@Preview(device = "id:pixel_9_pro")
@Composable
fun DRP_preview() {
    val navigationState = remember {
        com.melendez.caelum.ui.navigation.NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    DRP(navigator = Navigator(navigationState))
}
