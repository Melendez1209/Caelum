package com.melendez.caelum.ui.screens.settings

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.LocalNetworkPermissionEffect
import com.melendez.caelum.ui.viewmodel.settings.LlmProviderEditorViewModel
import com.melendez.caelum.util.llm.LlmProviderOption

/**
 * Bottom sheet that adds one model provider: pick a preset, enter the endpoint and API key, test
 * the connection and choose one of the models the provider exposes. The key is shown only here
 * and is stored encrypted once the sheet is saved.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LlmProviderEditor(onDismiss: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LlmProviderEditorViewModel(application) as T
    }
    val viewModel: LlmProviderEditorViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) { if (state.saved) onDismiss() }

    LocalNetworkPermissionEffect(viewModel.baseUrl)

    // Open fully expanded and pad for the IME: the partially expanded state does not react to the
    // keyboard, which would leave the focused field hidden behind it.
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.llm_add_provider),
                style = MaterialTheme.typography.titleLargeEmphasized
            )
            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LlmProviderOption.entries.forEach { option ->
                    FilterChip(
                        selected = state.option == option,
                        onClick = { viewModel.onOptionChange(option) },
                        label = { Text(text = stringResource(option.labelRes)) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                state = viewModel.nameState,
                modifier = Modifier.fillMaxWidth(),
                lineLimits = TextFieldLineLimits.SingleLine,
                label = { Text(text = stringResource(R.string.llm_provider_name)) }
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                state = viewModel.baseUrlState,
                modifier = Modifier.fillMaxWidth(),
                lineLimits = TextFieldLineLimits.SingleLine,
                enabled = state.option == LlmProviderOption.CUSTOM,
                label = { Text(text = stringResource(R.string.llm_base_url)) }
            )
            Spacer(modifier = Modifier.height(8.dp))

            LlmApiKeyField(state = viewModel.apiKeyState)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.modelsUnavailable) {
                OutlinedTextField(
                    state = viewModel.modelState,
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    label = { Text(text = stringResource(R.string.llm_model)) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                state.modelsError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Button(
                    onClick = viewModel::testConnection,
                    enabled = !state.isTesting && viewModel.model.isNotBlank()
                ) {
                    Text(
                        text = stringResource(
                            if (state.isTesting) R.string.llm_testing
                            else R.string.llm_test_connection
                        )
                    )
                }
            } else {
                Button(
                    onClick = viewModel::fetchModels,
                    enabled = !state.isLoadingModels &&
                            viewModel.baseUrl.isNotBlank() &&
                            viewModel.apiKey.isNotBlank()
                ) {
                    Text(
                        text = stringResource(
                            if (state.isLoadingModels) R.string.llm_testing
                            else R.string.llm_test_connection
                        )
                    )
                }
                if (state.models.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.llm_models),
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        state.models.forEach { model ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = viewModel.model == model,
                                        onClick = { viewModel.onModelChange(model) }
                                    )
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = viewModel.model == model,
                                    onClick = { viewModel.onModelChange(model) }
                                )
                                Text(
                                    text = model,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            state.message?.let { message ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
                enabled = viewModel.baseUrl.isNotBlank() &&
                        viewModel.model.isNotBlank() &&
                        viewModel.apiKey.isNotBlank() &&
                        !state.saved
            ) {
                Text(text = stringResource(R.string.save))
            }
        }
    }
}

@Composable
private fun LlmApiKeyField(state: TextFieldState) {
    var visible by remember { mutableStateOf(false) }
    OutlinedSecureTextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = stringResource(R.string.llm_api_key_hint)) },
        textObfuscationMode = if (visible) TextObfuscationMode.Visible
        else TextObfuscationMode.System,
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff
                    else Icons.Rounded.Visibility,
                    contentDescription = null
                )
            }
        }
    )
}
