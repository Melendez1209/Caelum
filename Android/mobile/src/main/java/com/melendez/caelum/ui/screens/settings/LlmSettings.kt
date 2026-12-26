package com.melendez.caelum.ui.screens.settings

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.LocalNetworkPermissionEffect
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.PreferenceSubtitle
import com.melendez.caelum.ui.components.PreferenceSwitch
import com.melendez.caelum.ui.components.SharedTopBar
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.viewmodel.settings.LlmProviderUi
import com.melendez.caelum.ui.viewmodel.settings.LlmSettingsViewModel
import com.melendez.caelum.util.llm.LlmProviderOption
import com.melendez.caelum.util.llm.webSearchCapability
import com.melendez.caelum.util.settings.PreferenceUtil

@Composable
fun LlmSettings(navigator: Navigator) {
    val application = LocalContext.current.applicationContext as Application
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LlmSettingsViewModel(application) as T
    }
    val viewModel: LlmSettingsViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val preferenceUtil: PreferenceUtil = viewModel()
    val settings by preferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null)

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenType = LocalScreenType.current

    var showEditor by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<LlmProviderUi?>(null) }

    LocalNetworkPermissionEffect(uiState.providers.firstOrNull { it.isActive }?.baseUrl)

    Column {
        SharedTopBar(
            title = stringResource(R.string.prophets),
            screenType = screenType,
            navController = navigator,
            scrollBehavior = scrollBehavior
        )
        LazyColumn(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            item {
                val notificationsEnabled = settings?.chatNotificationEnabled ?: true
                PreferenceSwitch(
                    title = stringResource(id = R.string.settings_chat_notifications),
                    description = stringResource(id = R.string.settings_chat_notifications_desc),
                    icon = Icons.Rounded.Notifications,
                    isChecked = notificationsEnabled,
                    onClick = { preferenceUtil.setChatNotificationEnabled(!notificationsEnabled) }
                )
            }
            item { PreferenceSubtitle(text = stringResource(R.string.llm_providers)) }
            if (uiState.providers.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.llm_no_providers),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
            items(uiState.providers, key = { it.id }) { provider ->
                ProviderRow(
                    provider = provider,
                    onActivate = { viewModel.activate(provider.id) },
                    onDelete = { deleteTarget = provider },
                    onModelChange = { viewModel.updateModel(provider.id, it) },
                    onRefreshModels = { viewModel.refreshModels(provider.id) }
                )
            }
            item {
                FilledTonalButton(
                    onClick = { showEditor = true },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Text(text = stringResource(R.string.llm_add_provider))
                }
            }
            item {
                Text(
                    text = stringResource(R.string.llm_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }

    if (showEditor) {
        LlmProviderEditor(onDismiss = { showEditor = false })
    }

    deleteTarget?.let { (val id, val name) ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(text = stringResource(R.string.llm_delete_provider)) },
            text = {
                Text(text = stringResource(R.string.llm_delete_provider_confirm, name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(id)
                        deleteTarget = null
                    }
                ) {
                    Text(text = stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun ProviderRow(
    provider: LlmProviderUi,
    onActivate: () -> Unit,
    onDelete: () -> Unit,
    onModelChange: (String) -> Unit,
    onRefreshModels: () -> Unit
) {
    Surface(
        onClick = onActivate,
        color = if (provider.isActive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = provider.isActive, onClick = onActivate)
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefreshModels,
                    enabled = !provider.modelsLoading
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.llm_refresh_models)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.llm_delete_provider)
                    )
                }
            }
            ModelSelector(
                provider = provider,
                onModelChange = onModelChange
            )
            if (provider.isActive) {
                val supported = LlmProviderOption.from(provider.optionValue)
                    ?.webSearchCapability()?.isSupported == true
                Text(
                    text = stringResource(
                        if (supported) R.string.llm_search_supported
                        else R.string.llm_search_unsupported
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp, top = 4.dp)
                )
            }
            provider.modelsError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 48.dp, top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ModelSelector(
    provider: LlmProviderUi,
    onModelChange: (String) -> Unit
) {
    val models = provider.models
    var expanded by remember { mutableStateOf(false) }

    if (models.isEmpty()) {
        val modelState = rememberTextFieldState(
            initialText = provider.model,
            onTextChanged = { onModelChange(it.toString()) }
        )
        OutlinedTextField(
            state = modelState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp),
            lineLimits = TextFieldLineLimits.SingleLine,
            label = { Text(text = stringResource(R.string.llm_model)) }
        )
        return
    }

    val options =
        if (provider.model.isNotEmpty() && provider.model !in models) {
            listOf(provider.model) + models
        } else {
            models
        }

    val selectedState = rememberTextFieldState(initialText = provider.model)
    LaunchedEffect(provider.model) {
        if (selectedState.text.toString() != provider.model) {
            selectedState.setTextAndPlaceCursorAtEnd(provider.model)
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            state = selectedState,
            readOnly = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            label = { Text(text = stringResource(R.string.llm_model)) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp)
                .menuAnchor(
                    ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                    enabled = true
                )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { model ->
                DropdownMenuItem(
                    text = { Text(text = model) },
                    onClick = {
                        onModelChange(model)
                        expanded = false
                    }
                )
            }
        }
    }
}
