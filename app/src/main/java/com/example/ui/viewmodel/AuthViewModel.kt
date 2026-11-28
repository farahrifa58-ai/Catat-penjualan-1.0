package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.repository.ActivationResult
import com.example.data.repository.AuthLicenseRepository
import com.example.data.repository.SessionCheckResult
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.TranslationHelper
import com.example.model.UserProfileDoc
import com.example.util.DeviceIdHelper
import com.example.util.GoogleAuthHelper
import com.example.util.GoogleSignInResult
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data class Unauthenticated(val errorMessage: String? = null) : AuthUiState
    data class NeedsActivation(
        val email: String,
        val suggestedBusinessName: String,
        val errorMessage: String? = null
    ) : AuthUiState
    data class Authenticated(
        val profile: UserProfileDoc
    ) : AuthUiState
}

class AuthViewModel(
    private val appContext: Context,
    private val authRepository: AuthLicenseRepository,
    private val preferences: UserPreferences
) : ViewModel() {

    val deviceId: String = DeviceIdHelper.getDeviceId(appContext)
    val language: StateFlow<AppLanguage> = preferences.language
    val themeMode: StateFlow<AppThemeMode> = preferences.themeMode

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Checking)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var hasAttemptedStartupCheck = false

    private val currentStrings: AppStrings
        get() = TranslationHelper.get(language.value)

    fun setLanguage(lang: AppLanguage) {
        preferences.setLanguage(lang)
    }

    fun initializeSession(activity: Activity?) {
        if (hasAttemptedStartupCheck) return
        hasAttemptedStartupCheck = true

        viewModelScope.launch {
            _authState.value = AuthUiState.Checking
            var user = Firebase.auth.currentUser
            if (user == null && activity != null) {
                user = GoogleAuthHelper.attemptAutoSignIn(activity)
            }
            if (user == null) {
                _authState.value = AuthUiState.Unauthenticated()
            } else {
                verifySignedInUser(user)
            }
        }
    }

    fun clearError() {
        when (val current = _authState.value) {
            is AuthUiState.Unauthenticated -> _authState.value = current.copy(errorMessage = null)
            is AuthUiState.NeedsActivation -> _authState.value = current.copy(errorMessage = null)
            else -> {}
        }
    }

    fun signInWithGoogleForLogin(activity: Activity) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            clearError()
            when (val result = GoogleAuthHelper.signInWithGoogle(activity)) {
                is GoogleSignInResult.Cancelled -> {
                    _isBusy.value = false
                }
                is GoogleSignInResult.Error -> {
                    _authState.value = AuthUiState.Unauthenticated(errorMessage = result.message)
                    _isBusy.value = false
                }
                is GoogleSignInResult.Success -> {
                    verifySignedInUser(result.user)
                    _isBusy.value = false
                }
            }
        }
    }

    fun registerAndActivateWithGoogle(
        activity: Activity,
        businessName: String,
        rawCode: String
    ) {
        if (_isBusy.value) return
        val strings = currentStrings
        val cleanName = businessName.trim()
        val cleanCode = rawCode.trim().uppercase()

        if (cleanName.isEmpty()) {
            _authState.value = AuthUiState.Unauthenticated(errorMessage = strings.authErrorBusinessNameRequired)
            return
        }
        if (cleanCode.isEmpty()) {
            _authState.value = AuthUiState.Unauthenticated(errorMessage = strings.authErrorCodeRequired)
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            clearError()
            val signedInUser = Firebase.auth.currentUser ?: when (val result = GoogleAuthHelper.signInWithGoogle(activity)) {
                is GoogleSignInResult.Cancelled -> {
                    _isBusy.value = false
                    return@launch
                }
                is GoogleSignInResult.Error -> {
                    _authState.value = AuthUiState.Unauthenticated(errorMessage = result.message)
                    _isBusy.value = false
                    return@launch
                }
                is GoogleSignInResult.Success -> result.user
            }

            when (val check = authRepository.checkAndBindSession(signedInUser, deviceId)) {
                is SessionCheckResult.Verified -> {
                    preferences.saveBusinessProfile(check.profile.toBusinessProfile())
                    _authState.value = AuthUiState.Authenticated(profile = check.profile)
                }
                is SessionCheckResult.DeviceMismatch -> {
                    GoogleAuthHelper.signOutWithCleanup(appContext)
                    _authState.value = AuthUiState.Unauthenticated(
                        errorMessage = strings.authErrorDeviceMismatch
                    )
                }
                is SessionCheckResult.AccountDisabled -> {
                    GoogleAuthHelper.signOutWithCleanup(appContext)
                    _authState.value = AuthUiState.Unauthenticated(
                        errorMessage = strings.authErrorAccountDisabled
                    )
                }
                is SessionCheckResult.Error -> {
                    _authState.value = AuthUiState.Unauthenticated(errorMessage = check.message)
                }
                is SessionCheckResult.NeedsActivation -> {
                    performActivation(signedInUser, cleanName, cleanCode)
                }
            }
            _isBusy.value = false
        }
    }

    fun activateSignedInAccount(businessName: String, rawCode: String) {
        if (_isBusy.value) return
        val strings = currentStrings
        val user = Firebase.auth.currentUser
        if (user == null) {
            _authState.value = AuthUiState.Unauthenticated()
            return
        }

        val cleanName = businessName.trim()
        val cleanCode = rawCode.trim().uppercase()
        if (cleanName.isEmpty()) {
            _authState.value = AuthUiState.NeedsActivation(
                email = user.email ?: "",
                suggestedBusinessName = user.displayName ?: "",
                errorMessage = strings.authErrorBusinessNameRequired
            )
            return
        }
        if (cleanCode.isEmpty()) {
            _authState.value = AuthUiState.NeedsActivation(
                email = user.email ?: "",
                suggestedBusinessName = cleanName,
                errorMessage = strings.authErrorCodeRequired
            )
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            performActivation(user, cleanName, cleanCode)
            _isBusy.value = false
        }
    }

    private suspend fun performActivation(
        user: FirebaseUser,
        businessName: String,
        code: String
    ) {
        val strings = currentStrings
        when (val result = authRepository.activateBuyerAccount(user, businessName, code, deviceId)) {
            is ActivationResult.Success -> {
                preferences.saveBusinessProfile(result.profile.toBusinessProfile())
                _authState.value = AuthUiState.Authenticated(profile = result.profile)
            }
            is ActivationResult.InvalidOrUsedCode -> {
                _authState.value = AuthUiState.NeedsActivation(
                    email = user.email ?: "",
                    suggestedBusinessName = businessName,
                    errorMessage = strings.authErrorInvalidCode
                )
            }
            is ActivationResult.Error -> {
                _authState.value = AuthUiState.NeedsActivation(
                    email = user.email ?: "",
                    suggestedBusinessName = businessName,
                    errorMessage = result.message
                )
            }
        }
    }

    private suspend fun verifySignedInUser(user: FirebaseUser) {
        val strings = currentStrings
        when (val check = authRepository.checkAndBindSession(user, deviceId)) {
            is SessionCheckResult.Verified -> {
                preferences.saveBusinessProfile(check.profile.toBusinessProfile())
                _authState.value = AuthUiState.Authenticated(profile = check.profile)
            }
            is SessionCheckResult.NeedsActivation -> {
                _authState.value = AuthUiState.NeedsActivation(
                    email = check.email,
                    suggestedBusinessName = check.displayName
                )
            }
            is SessionCheckResult.DeviceMismatch -> {
                GoogleAuthHelper.signOutWithCleanup(appContext)
                _authState.value = AuthUiState.Unauthenticated(
                    errorMessage = strings.authErrorDeviceMismatch
                )
            }
            is SessionCheckResult.AccountDisabled -> {
                GoogleAuthHelper.signOutWithCleanup(appContext)
                _authState.value = AuthUiState.Unauthenticated(
                    errorMessage = strings.authErrorAccountDisabled
                )
            }
            is SessionCheckResult.Error -> {
                _authState.value = AuthUiState.Unauthenticated(errorMessage = check.message)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _isBusy.value = true
            GoogleAuthHelper.signOutWithCleanup(appContext)
            _authState.value = AuthUiState.Unauthenticated()
            _isBusy.value = false
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                AuthViewModel(
                    appContext = appCtx,
                    authRepository = AuthLicenseRepository(appCtx),
                    preferences = UserPreferences.getInstance(appCtx)
                )
            }
        }
    }
}
