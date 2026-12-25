package com.melendez.caelum.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.LocalActivity
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.PreferenceSwitch
import com.melendez.caelum.ui.components.PreferenceSwitchWithDivider
import com.melendez.caelum.ui.components.SharedTopBar
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.Screens
import com.melendez.caelum.util.biometric.BiometricAuthenticator
import com.melendez.caelum.util.biometric.BiometricStatus
import com.melendez.caelum.util.settings.PreferenceUtil

@Composable
fun Privacy(navigator: Navigator) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenType = LocalScreenType.current
    Column {
        SharedTopBar(
            title = stringResource(R.string.privacy_settings),
            screenType = screenType,
            navController = navigator,
            scrollBehavior = scrollBehavior
        )
        Privacy_Content(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            navigator = navigator
        )
    }
}

@Composable
fun Privacy_Content(modifier: Modifier, navigator: Navigator) {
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
    val secureFlagEnabled = settings?.secureFlagEnabled == true
    val shareAuthRequired = settings?.shareAuthRequired == true
    val crashReportingEnabled = settings?.crashReportingEnabled == true

    LazyColumn(modifier = modifier) {
        item {
            PreferenceSwitchWithDivider(
                title = stringResource(R.string.privacy_biometric),
                description = stringResource(
                    if (biometricUsable) R.string.privacy_biometric_desc
                    else R.string.privacy_biometric_unavailable
                ),
                icon = Icons.Rounded.Fingerprint,
                // The row stays tappable so the detail page can explain why the toggle is off
                enabled = true,
                isSwitchEnabled = biometricUsable,
                isChecked = biometricEnabled,
                onClick = { navigator.navigate(Screens.Biometric) },
                onChecked = {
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
                },
            )
        }
        item {
            PreferenceSwitch(
                title = stringResource(R.string.privacy_share_auth),
                description = stringResource(
                    if (biometricEnabled) R.string.privacy_share_auth_desc
                    else R.string.privacy_share_auth_needs_biometric
                ),
                icon = Icons.Rounded.Security,
                enabled = biometricEnabled,
                isChecked = shareAuthRequired,
            ) { preferenceUtil.setShareAuthRequired(!shareAuthRequired) }
        }
        item {
            PreferenceSwitch(
                title = stringResource(R.string.privacy_secure_flag),
                description = stringResource(R.string.privacy_secure_flag_desc),
                icon = if (settings?.secureFlagEnabled == true) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                isChecked = secureFlagEnabled,
            ) { preferenceUtil.setSecureFlagEnabled(!secureFlagEnabled) }
        }
        item {
            PreferenceSwitch(
                title = stringResource(R.string.privacy_crash_reporting),
                description = stringResource(R.string.privacy_crash_reporting_desc),
                icon = Icons.Rounded.BugReport,
                isChecked = crashReportingEnabled,
            ) { preferenceUtil.setCrashReportingEnabled(!crashReportingEnabled) }
        }
    }
}

@Preview(device = "id:pixel_10_pro")
@Composable
private fun PrivacyPreview() {
    val navigationState = remember {
        com.melendez.caelum.ui.navigation.NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    Privacy(navigator = Navigator(navigationState))
}
