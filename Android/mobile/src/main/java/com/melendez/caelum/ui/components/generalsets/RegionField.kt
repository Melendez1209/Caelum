package com.melendez.caelum.ui.components.generalsets

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.Haptics.confirm
import com.melendez.caelum.ui.components.Haptics.reject
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.util.getCityName

@Composable
fun RegionField(
    state: TextFieldState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberEnabledHaptics()

    val locationNoDataMessage = stringResource(R.string.location_no_data)
    val locationFailedMessageFormat = stringResource(R.string.location_failed)
    val locationPermissionDeniedMessage = stringResource(R.string.location_permission_denied)

    val getLocation: () -> Unit = {
        try {
            val cityName = getCityName(context)

            if (cityName.isNotEmpty()) {
                haptics?.confirm()
                state.setTextAndPlaceCursorAtEnd(cityName)
            } else {
                haptics?.reject()
                Toast.makeText(context, locationNoDataMessage, Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            haptics?.reject()
            Toast.makeText(
                context,
                String.format(locationFailedMessageFormat, e.message),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            getLocation()
        } else {
            haptics?.reject()
            Toast.makeText(context, locationPermissionDeniedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.district)) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = {
                when {
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED -> getLocation()

                    else -> {
                        requestPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null
            )
            Text(
                text = stringResource(R.string.use_location),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
