package com.melendez.caelum.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.melendez.caelum.R
import com.melendez.caelum.util.biometric.AppLockPolicy
import com.melendez.caelum.util.biometric.AppLockState
import com.melendez.caelum.util.biometric.BiometricAuthenticator

/**
 * Shows [content] only after the user has passed the system biometric prompt. Until then a full
 * screen placeholder is shown, so protected content never enters the composition.
 */
@Composable
fun AppLockGate(
    biometricLockEnabled: Boolean,
    onCancel: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (!AppLockPolicy.shouldGate(biometricLockEnabled, AppLockState.isUnlocked())) {
        content()
        return
    }

    val activity = LocalActivity.current as? FragmentActivity
    val title = stringResource(R.string.privacy_verify_title)
    val subtitle = stringResource(R.string.privacy_verify_subtitle)

    // Ask for verification as soon as the screen opens instead of waiting for a tap;
    // the button below stays as a retry affordance after a cancelled attempt
    LaunchedEffect(activity) {
        activity?.let {
            BiometricAuthenticator.authenticate(
                activity = it,
                title = title,
                subtitle = subtitle,
                onSuccess = { AppLockState.markUnlocked() },
                onCancelled = {},
            )
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Button(
                onClick = {
                    activity?.let {
                        BiometricAuthenticator.authenticate(
                            activity = it,
                            title = title,
                            subtitle = subtitle,
                            onSuccess = { AppLockState.markUnlocked() },
                            onCancelled = {},
                        )
                    }
                },
                enabled = activity != null,
                modifier = Modifier.padding(top = 24.dp),
            ) { Text(text = stringResource(R.string.privacy_verify_action)) }
            TextButton(onClick = onCancel) { Text(text = stringResource(R.string.privacy_verify_cancel)) }
        }
    }
}
