@file:Suppress("DEPRECATION")

package com.melendez.caelum.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.AccountBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.SharedTopBar
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.viewmodel.SignInViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Signin(navigator: Navigator) {

    val viewModel: SignInViewModel = viewModel()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSuccessful by viewModel.isSuccessful.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenType = LocalScreenType.current

    // Whether the registration mode is active
    var isRegisterMode by remember { mutableStateOf(false) }

    // Registration step: 0 asks for email and password, 1 asks for the password again
    var registerStep by remember { mutableIntStateOf(0) }
    val passwordMismatchMessage = stringResource(R.string.password_mismatch)

    // Process after successful login
    LaunchedEffect(isSuccessful) {
        if (isSuccessful) {
            // Login successful, return to the previous screen or home
            Toast.makeText(
                context,
                if (isRegisterMode) "Registration successful" else "Login successful",
                Toast.LENGTH_SHORT
            ).show()
            viewModel.consumeSuccess()
            navigator.goBack()
        }
    }

    // Display error information
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        SharedTopBar(
            title = stringResource(if (isRegisterMode) R.string.sign_up else R.string.sign_in),
            screenType = screenType,
            navController = navigator,
            scrollBehavior = scrollBehavior
        )

        Surface(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentAlignment = Alignment.Center
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!viewModel.isAvailable) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.sign_in_unavailable),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = stringResource(R.string.sign_to),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 24.dp, bottom = 24.dp)
                        )
                    }

                    item {
                        // Email input field
                        LoginForm(
                            viewModel = viewModel,
                            isRegisterMode = isRegisterMode,
                            registerStep = registerStep,
                            onSubmit = {
                                if (!isRegisterMode) {
                                    viewModel.signInWithEmailPassword()
                                } else if (registerStep == 0) {
                                    registerStep = 1
                                } else if (
                                    viewModel.passwordState.text.toString() ==
                                    viewModel.confirmPasswordState.text.toString()
                                ) {
                                    viewModel.signUpWithEmailPassword()
                                } else {
                                    Toast.makeText(
                                        context,
                                        passwordMismatchMessage,
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))

                        // Forgot password button
                        if (!isRegisterMode) {
                            TextButton(onClick = { /* Forgot password processing */ }) {
                                Text(text = stringResource(R.string.forgot_password))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Switch between login/registration mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(if (isRegisterMode) R.string.has_account else R.string.no_account),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TextButton(
                                onClick = {
                                    isRegisterMode = !isRegisterMode
                                    registerStep = 0
                                }
                            ) {
                                Text(
                                    text = stringResource(if (isRegisterMode) R.string.sign_in else R.string.sign_up),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    item {
                        // Separator and "or" text
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Divider(modifier = Modifier.weight(1f))
                            Text(
                                text = stringResource(R.string.or_continue_with),
                                modifier = Modifier.padding(horizontal = 16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Divider(modifier = Modifier.weight(1f))
                        }
                    }

                    item {
                        // Google sign-in button
                        ElevatedButton(
                            onClick = { viewModel.signInWithGoogle(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBox,
                                contentDescription = "Google",
                                modifier = Modifier
                                    .padding(end = 8.dp)
                            )
                            Text(text = stringResource(R.string.google_sign_in))
                        }

                        // GitHub sign-in button
                        ElevatedButton(
                            onClick = {
                                viewModel.signInWithGitHub(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBox,
                                contentDescription = "GitHub",
                                modifier = Modifier
                                    .padding(end = 8.dp)
                            )
                            Text(text = stringResource(R.string.github_sign_in))
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }

                // Loading indicator
                if (isLoading) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingIndicator()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoginForm(
    viewModel: SignInViewModel,
    isRegisterMode: Boolean,
    registerStep: Int,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Email input field
        OutlinedTextField(
            state = viewModel.emailState,
            label = { Text(stringResource(R.string.email)) },
            placeholder = { Text(stringResource(R.string.email_hint)) },
            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
            trailingIcon = {
                if (viewModel.emailState.text.isNotEmpty()) {
                    IconButton(onClick = { viewModel.emailState.clearText() }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.clear)
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            onKeyboardAction = { focusManager.moveFocus(FocusDirection.Down) },
            lineLimits = TextFieldLineLimits.SingleLine
        )

        // Password input field
        OutlinedSecureTextField(
            state = viewModel.passwordState,
            label = { Text(stringResource(R.string.password)) },
            placeholder = { Text(stringResource(R.string.password_hint)) },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            textObfuscationMode = if (passwordVisible) TextObfuscationMode.Visible
            else TextObfuscationMode.System,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            onKeyboardAction = {
                focusManager.clearFocus()
                onSubmit()
            }
        )

        // Confirm password field, animated in after the first registration step
        AnimatedVisibility(
            visible = isRegisterMode && registerStep > 0,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            OutlinedSecureTextField(
                state = viewModel.confirmPasswordState,
                label = { Text(stringResource(R.string.confirm_password)) },
                placeholder = { Text(stringResource(R.string.password_hint)) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.Visibility
                            else Icons.Filled.VisibilityOff,
                            contentDescription = if (passwordVisible) "Hide password"
                            else "Show password"
                        )
                    }
                },
                textObfuscationMode = if (passwordVisible) TextObfuscationMode.Visible
                else TextObfuscationMode.System,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                onKeyboardAction = {
                    focusManager.clearFocus()
                    onSubmit()
                }
            )
        }

        Button(
            onClick = {
                focusManager.clearFocus()
                onSubmit()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Text(
                text = stringResource(
                    when {
                        !isRegisterMode -> R.string.email_sign_in
                        registerStep == 0 -> R.string.next
                        else -> R.string.sign_up
                    }
                ),
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

@PreviewScreenSizes
@Preview(device = "id:pixel_9_pro")
@Composable
fun SigninPreview() {
    val navigationState = remember {
        com.melendez.caelum.ui.navigation.NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    Signin(navigator = Navigator(navigationState))
}
