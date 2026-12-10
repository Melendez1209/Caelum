package com.melendez.caelum.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.melendez.caelum.util.LocalNetworkAddress

/**
 * Android 17 gates local network access behind a runtime permission. Ask once when [baseUrl]
 * points at a local endpoint so self-hosted assistants keep working. Used where the endpoint is
 * known but not necessarily shown, such as the provider list and the add-provider sheet.
 */
@Composable
fun LocalNetworkPermissionEffect(baseUrl: String?) {
    val context = LocalContext.current
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(baseUrl) {
        if (Build.VERSION.SDK_INT < 37 || requested) return@LaunchedEffect
        if (baseUrl.isNullOrBlank() || !LocalNetworkAddress.isLocal(baseUrl)) return@LaunchedEffect
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_LOCAL_NETWORK
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return@LaunchedEffect
        requested = true
        launcher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }
}
