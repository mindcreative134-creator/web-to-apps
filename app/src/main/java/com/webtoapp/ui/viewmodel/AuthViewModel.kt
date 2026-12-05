package com.webtoapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webtoapp.core.auth.AuthRepository
import com.webtoapp.core.auth.AuthResult
import com.webtoapp.core.auth.ProStatus
import com.webtoapp.core.auth.ReferralInfo
import com.webtoapp.core.auth.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Auth ViewModel - handles login/register/user state/password/account deletion.
 */
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    // --- States ---

    private val _authState = MutableStateFlow<AuthState>(
        if (authRepository.isLoggedIn()) {
            val user = authRepository.getCachedUser()
            if (user != null) AuthState.LoggedIn(user) else AuthState.LoggedOut
        } else {
            AuthState.LoggedOut
        }
    )
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _loginState = MutableStateFlow<FormState>(FormState.Idle)
    val loginState: StateFlow<FormState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow<FormState>(FormState.Idle)
    val registerState: StateFlow<FormState> = _registerState.asStateFlow()

    private val _proStatus = MutableStateFlow<ProStatus?>(null)
    val proStatus: StateFlow<ProStatus?> = _proStatus.asStateFlow()

    // Password state
    private val _passwordState = MutableStateFlow<FormState>(FormState.Idle)
    val passwordState: StateFlow<FormState> = _passwordState.asStateFlow()

    // Forgot-password state
    private val _forgotPasswordState = MutableStateFlow<FormState>(FormState.Idle)
    val forgotPasswordState: StateFlow<FormState> = _forgotPasswordState.asStateFlow()

    // Reset-code send state
    private val _resetCodeState = MutableStateFlow<FormState>(FormState.Idle)
    val resetCodeState: StateFlow<FormState> = _resetCodeState.asStateFlow()

    // Account deletion state
    private val _deleteAccountState = MutableStateFlow<FormState>(FormState.Idle)
    val deleteAccountState: StateFlow<FormState> = _deleteAccountState.asStateFlow()

    // Verification-code send state
    private val _sendCodeState = MutableStateFlow<FormState>(FormState.Idle)
    val sendCodeState: StateFlow<FormState> = _sendCodeState.asStateFlow()

    // Avatar upload state
    private val _avatarUploadState = MutableStateFlow<FormState>(FormState.Idle)
    val avatarUploadState: StateFlow<FormState> = _avatarUploadState.asStateFlow()

    // Refer & Earn state
    private val _referralInfo = MutableStateFlow<ReferralInfo?>(null)
    val referralInfo: StateFlow<ReferralInfo?> = _referralInfo.asStateFlow()

    private val _referralClaimState = MutableStateFlow<FormState>(FormState.Idle)
    val referralClaimState: StateFlow<FormState> = _referralClaimState.asStateFlow()

    private var heartbeatJob: Job? = null

    init {
        // Refresh profile when already signed in
        if (authRepository.isLoggedIn()) {
            viewModelScope.launch {
                when (val result = authRepository.refreshProfile()) {
                    is AuthResult.Success -> {
                        _authState.value = AuthState.LoggedIn(result.data)
                    }
                    is AuthResult.Error -> {
                        // Token may have expired
                        if (result.message.contains("") || result.message.contains("Login")) {
                            _authState.value = AuthState.LoggedOut
                        }
                    }
                }
            }
            startHeartbeat()
        }
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = viewModelScope.launch {
            while (true) {
                delay(60_000) // 60 seconds
                if (authRepository.isLoggedIn()) {
                    authRepository.heartbeat()
                } else {
                    break
                }
            }
        }
    }

    private fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    // --- Login ---

    fun login(account: String, password: String) {
        if (account.isBlank() || password.isBlank()) {
            _loginState.value = FormState.Error("Password")
            return
        }
        viewModelScope.launch {
            _loginState.value = FormState.Loading
            when (val result = authRepository.login(account, password)) {
                is AuthResult.Success -> {
                    _authState.value = AuthState.LoggedIn(result.data)
                    _loginState.value = FormState.Success("LoginSuccess")
                    loadProStatus()
                    startHeartbeat()
                }
                is AuthResult.Error -> {
                    _loginState.value = FormState.Error(result.message)
                }
            }
        }
    }

    // --- Send Verification Code ---

    fun sendVerificationCode(email: String) {
        if (email.isBlank()) {
            _sendCodeState.value = FormState.Error("Email")
            return
        }
        viewModelScope.launch {
            _sendCodeState.value = FormState.Loading
            when (val result = authRepository.sendVerificationCode(email)) {
                is AuthResult.Success -> {
                    _sendCodeState.value = FormState.Success(result.data)
                }
                is AuthResult.Error -> {
                    _sendCodeState.value = FormState.Error(result.message)
                }
            }
        }
    }

    // --- Register ---

    fun register(
        email: String,
        username: String,
        password: String,
        confirmPassword: String,
        verificationCode: String = "",
        referralCode: String = ""
    ) {
        if (email.isBlank() || username.isBlank() || password.isBlank()) {
            _registerState.value = FormState.Error("Please fill all fields")
            return
        }
        if (password != confirmPassword) {
            _registerState.value = FormState.Error("Passwords do not match")
            return
        }
        if (password.length < 6) {
            _registerState.value = FormState.Error("Password must be at least 6 characters")
            return
        }
        if (!username.matches(Regex("^[a-zA-Z0-9_]+$"))) {
            _registerState.value = FormState.Error("Username can only contain letters, numbers and underscores")
            return
        }
        viewModelScope.launch {
            _registerState.value = FormState.Loading
            // No verification code needed — server activates user directly
            when (val result = authRepository.register(email, username, password, "", referralCode)) {
                is AuthResult.Success -> {
                    _authState.value = AuthState.LoggedIn(result.data)
                    _registerState.value = FormState.Success("RegisterSuccess")
                    loadProStatus()
                    startHeartbeat()
                }
                is AuthResult.Error -> {
                    _registerState.value = FormState.Error(result.message)
                }
            }
        }
    }

    // --- Logout (invalidate server token) ---

    fun logout() {
        viewModelScope.launch {
            stopHeartbeat()
            authRepository.logout()
            _authState.value = AuthState.LoggedOut
            _proStatus.value = null
            _referralInfo.value = null
        }
    }

    /**
     * Log out from all devices.
     */
    fun logoutAll() {
        viewModelScope.launch {
            authRepository.logoutAll()
            _authState.value = AuthState.LoggedOut
            _proStatus.value = null
            _referralInfo.value = null
        }
    }

    // --- Refresh ---

    fun refreshProfile() {
        viewModelScope.launch {
            when (val result = authRepository.refreshProfile()) {
                is AuthResult.Success -> {
                    _authState.value = AuthState.LoggedIn(result.data)
                }
                is AuthResult.Error -> { /* Comment */ }
            }
        }
    }

    private fun loadProStatus() {
        viewModelScope.launch {
            when (val result = authRepository.getProStatus()) {
                is AuthResult.Success -> {
                    _proStatus.value = result.data
                }
                is AuthResult.Error -> { /* Comment */ }
            }
        }
    }

    // --- Password Management ---

    /**
     * Change password.
     */
    fun changePassword(currentPassword: String, newPassword: String, confirmNewPassword: String) {
        if (currentPassword.isBlank() || newPassword.isBlank()) {
            _passwordState.value = FormState.Error("")
            return
        }
        if (newPassword != confirmNewPassword) {
            _passwordState.value = FormState.Error("Password")
            return
        }
        if (newPassword.length < 6) {
            _passwordState.value = FormState.Error("Password 6 ")
            return
        }
        viewModelScope.launch {
            _passwordState.value = FormState.Loading
            when (val result = authRepository.changePassword(currentPassword, newPassword)) {
                is AuthResult.Success -> {
                    _passwordState.value = FormState.Success(result.data)
                    // Re-login required after password change
                    _authState.value = AuthState.LoggedOut
                    _proStatus.value = null
                }
                is AuthResult.Error -> {
                    _passwordState.value = FormState.Error(result.message)
                }
            }
        }
    }

    /**
     * Send password reset code.
     */
    fun sendResetCode(email: String) {
        if (email.isBlank()) {
            _resetCodeState.value = FormState.Error("Email")
            return
        }
        viewModelScope.launch {
            _resetCodeState.value = FormState.Loading
            when (val result = authRepository.forgotPassword(email)) {
                is AuthResult.Success -> {
                    _resetCodeState.value = FormState.Success(result.data)
                }
                is AuthResult.Error -> {
                    _resetCodeState.value = FormState.Error(result.message)
                }
            }
        }
    }

    /**
     * Reset password (verification code flow).
     */
    fun resetPassword(email: String, code: String, newPassword: String) {
        if (email.isBlank() || code.isBlank() || newPassword.isBlank()) {
            _forgotPasswordState.value = FormState.Error("")
            return
        }
        if (code.length != 6) {
            _forgotPasswordState.value = FormState.Error("Verification Code 6 ")
            return
        }
        if (newPassword.length < 6) {
            _forgotPasswordState.value = FormState.Error("Password 6 ")
            return
        }
        viewModelScope.launch {
            _forgotPasswordState.value = FormState.Loading
            when (val result = authRepository.resetPassword(email, code, newPassword)) {
                is AuthResult.Success -> {
                    // Auto-login: set auth state → UI auto-transitions to ProfileScreen
                    _authState.value = AuthState.LoggedIn(result.data)
                    _forgotPasswordState.value = FormState.Success("Password")
                    loadProStatus()
                    startHeartbeat()
                }
                is AuthResult.Error -> {
                    _forgotPasswordState.value = FormState.Error(result.message)
                }
            }
        }
    }

    // --- Account Deletion ---

    /**
     * Permanently delete account.
     */
    fun deleteAccount(password: String, reason: String = "") {
        if (password.isBlank()) {
            _deleteAccountState.value = FormState.Error("PasswordDelete")
            return
        }
        viewModelScope.launch {
            _deleteAccountState.value = FormState.Loading
            when (val result = authRepository.deleteAccount(password, reason)) {
                is AuthResult.Success -> {
                    _deleteAccountState.value = FormState.Success(result.data)
                    _authState.value = AuthState.LoggedOut
                    _proStatus.value = null
                }
                is AuthResult.Error -> {
                    _deleteAccountState.value = FormState.Error(result.message)
                }
            }
        }
    }

    // --- Avatar Upload ---

    /**
     * Upload avatar.
     */
    fun uploadAvatar(imageBytes: ByteArray, mimeType: String = "image/jpeg") {
        viewModelScope.launch {
            _avatarUploadState.value = FormState.Loading
            when (val result = authRepository.uploadAvatar(imageBytes, mimeType)) {
                is AuthResult.Success -> {
                    _avatarUploadState.value = FormState.Success("Success")
                    // Refresh profile to get new avatar URL
                    refreshProfile()
                }
                is AuthResult.Error -> {
                    _avatarUploadState.value = FormState.Error(result.message)
                }
            }
        }
    }

    // --- Google Login ---

    fun googleLogin(idToken: String) {
        viewModelScope.launch {
            _loginState.value = FormState.Loading
            when (val result = authRepository.googleLogin(idToken)) {
                is AuthResult.Success -> {
                    _authState.value = AuthState.LoggedIn(result.data)
                    _loginState.value = FormState.Success("Google LoginSuccess")
                    loadProStatus()
                    startHeartbeat()
                }
                is AuthResult.Error -> {
                    _loginState.value = FormState.Error(result.message)
                }
            }
        }
    }

    // --- Reset Form State ---

    fun resetLoginState() {
        _loginState.value = FormState.Idle
    }

    fun resetRegisterState() {
        _registerState.value = FormState.Idle
    }

    fun resetPasswordState() {
        _passwordState.value = FormState.Idle
    }

    fun resetForgotPasswordState() {
        _forgotPasswordState.value = FormState.Idle
    }

    fun resetResetCodeState() {
        _resetCodeState.value = FormState.Idle
    }

    fun resetDeleteAccountState() {
        _deleteAccountState.value = FormState.Idle
    }

    fun resetSendCodeState() {
        _sendCodeState.value = FormState.Idle
    }

    fun resetAvatarUploadState() {
        _avatarUploadState.value = FormState.Idle
    }

    // --- Edit Profile ---

    private val _updateProfileState = MutableStateFlow<FormState>(FormState.Idle)
    val updateProfileState: StateFlow<FormState> = _updateProfileState.asStateFlow()

    fun updateProfile(username: String? = null) {
        viewModelScope.launch {
            _updateProfileState.value = FormState.Loading
            when (val result = authRepository.updateProfile(username = username)) {
                is AuthResult.Success -> {
                    _updateProfileState.value = FormState.Success("")
                    _authState.value = AuthState.LoggedIn(result.data)
                }
                is AuthResult.Error -> {
                    _updateProfileState.value = FormState.Error(result.message)
                }
            }
        }
    }

    fun resetUpdateProfileState() {
        _updateProfileState.value = FormState.Idle
    }

    // --- Bind Email ---

    private val _bindEmailState = MutableStateFlow<FormState>(FormState.Idle)
    val bindEmailState: StateFlow<FormState> = _bindEmailState.asStateFlow()

    fun bindEmail(email: String, verificationCode: String) {
        if (email.isBlank()) {
            _bindEmailState.value = FormState.Error("Email")
            return
        }
        if (verificationCode.isBlank()) {
            _bindEmailState.value = FormState.Error("Verification Code")
            return
        }
        viewModelScope.launch {
            _bindEmailState.value = FormState.Loading
            when (val result = authRepository.bindEmail(email, verificationCode)) {
                is AuthResult.Success -> {
                    _bindEmailState.value = FormState.Success(result.data)
                    refreshProfile() // Comment
                }
                is AuthResult.Error -> {
                    _bindEmailState.value = FormState.Error(result.message)
                }
            }
        }
    }

    fun resetBindEmailState() {
        _bindEmailState.value = FormState.Idle
    }

    // --- Refresh Pro State (public, callable externally) ---

    fun refreshProStatus() {
        loadProStatus()
    }

    // --- Refer & Earn ---

    fun loadReferralInfo() {
        viewModelScope.launch {
            when (val result = authRepository.getReferralInfo()) {
                is AuthResult.Success -> _referralInfo.value = result.data
                is AuthResult.Error -> Unit
            }
        }
    }

    fun applyReferralCode(code: String) {
        val clean = code.trim().uppercase()
        if (clean.isBlank()) {
            _referralClaimState.value = FormState.Error("Please enter a referral code")
            return
        }
        viewModelScope.launch {
            _referralClaimState.value = FormState.Loading
            when (val result = authRepository.applyReferralCode(clean)) {
                is AuthResult.Success -> {
                    _authState.value = AuthState.LoggedIn(result.data.user)
                    _referralInfo.value = result.data.referral
                    _referralClaimState.value = FormState.Success(result.data.message)
                    loadProStatus()
                }
                is AuthResult.Error -> {
                    _referralClaimState.value = FormState.Error(result.message)
                }
            }
        }
    }

    fun resetReferralClaimState() {
        _referralClaimState.value = FormState.Idle
    }
}

// --- State Definitions ---

sealed class AuthState {
    data object LoggedOut : AuthState()
    data class LoggedIn(val user: UserProfile) : AuthState()
}

sealed class FormState {
    data object Idle : FormState()
    data object Loading : FormState()
    data class Success(val message: String) : FormState()
    data class Error(val message: String) : FormState()
}


