package com.melendez.caelum.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.LocalActivity
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.PreferenceDropdown
import com.melendez.caelum.ui.components.PreferenceSubtitle
import com.melendez.caelum.ui.components.PreferenceSwitch
import com.melendez.caelum.ui.components.SharedTopBar
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.Screens
import com.melendez.caelum.util.biometric.BiometricAuthenticator
import com.melendez.caelum.util.biometric.BiometricStatus
import com.melendez.caelum.util.biometric.ProtectedScreen
import com.melendez.caelum.util.biometric.toProtectedScreenSet
import com.melendez.caelum.util.settings.PreferenceUtil

@Composable
fun Biometric(navigator: Navigator) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenType = LocalScreenType.current
    Column {
        SharedTopBar(
            title = stringResource(R.string.privacy_biometric),
            screenType = screenType,
            navController = navigator,
            scrollBehavior = scrollBehavior
        )
        Biometric_Content(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        )
    }
}

@Composable
fun Biometric_Content(modifier: Modifier) {
    val preferenceUtil: PreferenceUtil = viewModel()
    val settings = preferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null).value

    val activity = LocalActivity.current as? FragmentActivity
    var biometricUsable by remember { mutableStateOf(false) }
    LaunchedEffect(activity) {
        biometricUsable = activity?.let {
            BiometricAuthenticator.checkAvailability(it) == BiometricStatus.AVAILABLE
        } ?: false
    }

    val verifyTitle = stringResource(R.string.privacy_verify_title)
    val verifySubtitle = stringResource(R.string.privacy_verify_subtitle)

    val biometricEnabled = settings?.biometricLockEnabled == true
    val protectedScreens = (settings?.protectedScreens ?: "").toProtectedScreenSet()
    val lockTimeoutMinutes = settings?.lockTimeoutMinutes ?: 15
    val timeoutOptions = listOf(5, 10, 15, 30, 60, 120)

    LazyColumn(modifier = modifier) {
        item {
            PreferenceSwitch(
                title = stringResource(R.string.privacy_biometric_enable),
                icon = Icons.Rounded.Fingerprint,
                enabled = biometricUsable,
                isChecked = biometricEnabled,
                // The toggle only flips after the system prompt succeeds, so do not pretend it
                // has changed while the dialogue is still open
                hapticFeedback = false,
            ) {
                // Enabling and disabling the lock both confirm the user's identity first, so a
                // borrowed phone cannot simply switch the protection off
                if (activity != null) {
                    BiometricAuthenticator.authenticate(
                        activity = activity,
                        title = verifyTitle,
                        subtitle = verifySubtitle,
                        onSuccess = {
                            preferenceUtil.setBiometricLockEnabled(!biometricEnabled)
                        },
                        onCancelled = {},
                    )
                }
            }
        }
        item {
            PreferenceDropdown(
                title = stringResource(R.string.privacy_lock_timeout),
                description = stringResource(R.string.privacy_lock_timeout_desc),
                icon = Icons.Rounded.Timer,
                enabled = biometricEnabled,
                options = timeoutOptions.map { timeoutLabel(it) },
                selectedIndex = timeoutOptions.indexOf(lockTimeoutMinutes).coerceAtLeast(0),
                onSelected = { index ->
                    preferenceUtil.setLockTimeoutMinutes(timeoutOptions[index])
                },
            )
        }
        item { PreferenceSubtitle(text = stringResource(R.string.privacy_pages)) }
        items(ProtectedScreen.all) { screen ->
            PreferenceSwitch(
                title = stringResource(screenTitleRes(screen)),
                isChecked = screen in protectedScreens,
                enabled = biometricEnabled,
            ) {
                val next = if (screen in protectedScreens) {
                    protectedScreens - screen
                } else {
                    protectedScreens + screen
                }
                preferenceUtil.setProtectedScreens(next)
            }
        }
    }
}

private fun screenTitleRes(screen: String): Int = when (screen) {
    ProtectedScreen.DETAIL -> R.string.privacy_page_detail
    ProtectedScreen.HISTORY -> R.string.privacy_page_history
    else -> R.string.privacy_page_prophets
}

/** Shows whole hours from one hour up, and minutes below that. */
@Composable
private fun timeoutLabel(minutes: Int): String {
    val hours = minutes / 60
    return if (minutes >= 60) {
        pluralStringResource(R.plurals.privacy_timeout_hours, hours, hours)
    } else {
        pluralStringResource(R.plurals.privacy_timeout_minutes, minutes, minutes)
    }
}

@Preview(device = "id:pixel_10_pro")
@Composable
private fun BiometricPreview() {
    val navigationState = remember {
        com.melendez.caelum.ui.navigation.NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    Biometric(navigator = Navigator(navigationState))
}