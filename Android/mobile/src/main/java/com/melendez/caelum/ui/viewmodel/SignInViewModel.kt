@file:Suppress("DEPRECATION")

package com.melendez.caelum.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.text.input.TextFieldState
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.melendez.caelum.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SignInViewModel : ViewModel() {
    // Null while the project is not wired up to Google services; the sign-in entries then stay
    // inert and the screen shows an unavailable notice instead of crashing
    private val auth: FirebaseAuth? =
        runCatching { FirebaseAuth.getInstance() }.getOrNull()

    val isAvailable: Boolean
        get() = auth != null

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _isSuccessful = MutableStateFlow(false)
    val isSuccessful = _isSuccessful.asStateFlow()

    val emailState = TextFieldState()
    val passwordState = TextFieldState()
    val confirmPasswordState = TextFieldState()

    fun signInWithEmailPassword() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null

                if (emailState.text.isBlank() || passwordState.text.isBlank()) {
                    _errorMessage.value = "Email and password cannot be empty"
                    return@launch
                }

                val auth = this@SignInViewModel.auth ?: return@launch
                auth.signInWithEmailAndPassword(
                    emailState.text.toString(),
                    passwordState.text.toString()
                ).await()
                _isSuccessful.value = true
            } catch (e: Exception) {
                Log.e("SignInViewModel", "Login Failed", e)
                _errorMessage.value = e.localizedMessage ?: "Login failed, please try again later"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signUpWithEmailPassword() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null

                if (emailState.text.isBlank() || passwordState.text.isBlank()) {
                    _errorMessage.value = "Email and password cannot be empty"
                    return@launch
                }

                val auth = this@SignInViewModel.auth ?: return@launch
                auth.createUserWithEmailAndPassword(
                    emailState.text.toString(),
                    passwordState.text.toString()
                ).await()
                _isSuccessful.value = true
            } catch (e: Exception) {
                Log.e("SignInViewModel", "Registration Failed", e)
                _errorMessage.value =
                    e.localizedMessage ?: "Registration failed, please try again later"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null

                val auth = this@SignInViewModel.auth ?: return@launch
                val credentialManager = CredentialManager.create(context)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(context.getString(R.string.default_web_client_id))
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val response = credentialManager.getCredential(
                    context = context,
                    request = request
                )
                val idToken = (response.credential as? GoogleIdTokenCredential)?.idToken

                if (idToken != null) {
                    val credential = GoogleAuthProvider.getCredential(idToken, null)
                    auth.signInWithCredential(credential).await()
                    _isSuccessful.value = true
                } else {
                    _errorMessage.value = "Google login failed. Please try again later."
                }
            } catch (e: GetCredentialCancellationException) {
                // The user backed out of the account picker
                Log.d("SignInViewModel", "Google sign-in cancelled")
            } catch (e: NoCredentialException) {
                // No Google account is available on the device, or the provider returned no
                // credential; the email and password form remains the fallback
                Log.w("SignInViewModel", "No Google credential available", e)
                _errorMessage.value = "No Google account available on this device"
            } catch (e: GetCredentialException) {
                Log.e("SignInViewModel", "Google login failed.", e)
                _errorMessage.value =
                    e.localizedMessage ?: "Google login failed. Please try again later."
            } catch (e: Exception) {
                Log.e("SignInViewModel", "Google login failed.", e)
                _errorMessage.value =
                    e.localizedMessage ?: "Google login failed, please try again later."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signInWithGitHub(context: Context) {
        val auth = this@SignInViewModel.auth ?: return
        val provider = OAuthProvider.newBuilder("github.com")
        provider.addCustomParameter("login", "")

        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null

                val pendingResultTask = auth.pendingAuthResult
                if (pendingResultTask != null) {
                    pendingResultTask.await()
                    _isSuccessful.value = true
                } else {
                    auth.startActivityForSignInWithProvider(
                        context as Activity,
                        provider.build()
                    )
                        .addOnSuccessListener {
                            _isSuccessful.value = true
                            _isLoading.value = false
                        }
                        .addOnFailureListener { e ->
                            Log.e("SignInViewModel", "GitHub login failed", e)
                            _errorMessage.value =
                                e.localizedMessage ?: "GitHub login failed. Please try again later."
                            _isLoading.value = false
                        }
                }
            } catch (e: Exception) {
                Log.e("SignInViewModel", "GitHub login failed", e)
                _errorMessage.value =
                    e.localizedMessage ?: "GitHub login failed. Please try again later."
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    /**
     * Clears the success flag after the screen has shown the confirmation, so re-entering the
     * screen does not replay the "signed in" message
     */
    fun consumeSuccess() {
        _isSuccessful.value = false
    }
}
