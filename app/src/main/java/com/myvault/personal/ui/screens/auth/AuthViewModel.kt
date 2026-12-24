package com.myvault.personal.ui.screens.auth

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import com.myvault.personal.MyVaultApp
import com.myvault.personal.security.biometric.BiometricAuthManager
import com.myvault.personal.security.vault.SecurityPreferences
import com.myvault.personal.security.vault.SessionManager
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val securityPreferences: SecurityPreferences = MyVaultApp.instance.securityPreferences
    private val sessionManager: SessionManager = MyVaultApp.instance.sessionManager
    private val biometricAuthManager: BiometricAuthManager = MyVaultApp.instance.biometricAuthManager

    val isPinCreated: Boolean
        get() = securityPreferences.isPinCreated

    val isBiometricAvailable: Boolean
        get() = biometricAuthManager.canAuthenticate()

    val isBiometricEnabled: Boolean
        get() = securityPreferences.isBiometricEnabled

    private val _pinInput = MutableStateFlow("")
    val pinInput: StateFlow<String> = _pinInput.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isError = MutableStateFlow(false)
    val isError: StateFlow<Boolean> = _isError.asStateFlow()

    private val _isProcessingPin = MutableStateFlow(false)
    val isProcessingPin: StateFlow<Boolean> = _isProcessingPin.asStateFlow()

    private val _remainingLockoutSeconds = MutableStateFlow(securityPreferences.getRemainingLockoutSeconds())
    val remainingLockoutSeconds: StateFlow<Long> = _remainingLockoutSeconds.asStateFlow()

    private var countdownJob: Job? = null

    init {
        checkAndStartLockoutCountdown()
    }

    fun checkAndStartLockoutCountdown() {
        val remaining = securityPreferences.getRemainingLockoutSeconds()
        _remainingLockoutSeconds.value = remaining
        if (remaining > 0L) {
            startLockoutCountdown()
        }
    }

    private fun startLockoutCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (true) {
                val remaining = securityPreferences.getRemainingLockoutSeconds()
                _remainingLockoutSeconds.value = remaining
                if (remaining <= 0L) {
                    _errorMessage.value = null
                    break
                }
                delay(1000)
            }
        }
    }

    // PIN Setup State
    private val _setupStep = MutableStateFlow(SetupStep.ENTER_PIN)
    val setupStep: StateFlow<SetupStep> = _setupStep.asStateFlow()

    private var firstEnteredPin = ""

    enum class SetupStep {
        ENTER_PIN,
        CONFIRM_PIN,
        ENABLE_BIOMETRIC
    }

    /**
     * Pure state update: Appends a digit if length < 4 and not processing.
     * Does NOT perform validation or navigation in this click handler.
     */
    fun onDigit(digit: String) {
        if (_isProcessingPin.value || _pinInput.value.length >= 4 || securityPreferences.isLockedOut()) return
        _errorMessage.value = null
        _isError.value = false
        _pinInput.value += digit
    }

    /**
     * Pure state update: Appends a digit for setup flow.
     */
    fun onSetupDigit(digit: String) {
        if (_isProcessingPin.value || _pinInput.value.length >= 4) return
        _errorMessage.value = null
        _isError.value = false
        _pinInput.value += digit
    }

    /**
     * Deletes the last entered digit.
     */
    fun onDelete() {
        if (_isProcessingPin.value) return
        if (_pinInput.value.isNotEmpty()) {
            _pinInput.value = _pinInput.value.dropLast(1)
            _errorMessage.value = null
            _isError.value = false
        }
    }

    /**
     * Verifies the 4-digit PIN for unlocking.
     * Invoked from LaunchedEffect after the 4th filled indicator has been visibly rendered.
     */
    suspend fun validateUnlockPin(onUnlockSuccess: () -> Unit) {
        if (_pinInput.value.length != 4 || _isProcessingPin.value) return

        if (securityPreferences.isLockedOut()) {
            val remaining = securityPreferences.getRemainingLockoutSeconds()
            _remainingLockoutSeconds.value = remaining
            _isError.value = true
            _errorMessage.value = "Too many incorrect attempts. Try again in ${remaining}s."
            _pinInput.value = ""
            startLockoutCountdown()
            return
        }

        _isProcessingPin.value = true
        val pin = _pinInput.value

        if (securityPreferences.verifyPin(pin)) {
            securityPreferences.resetFailedPinAttempts()
            _remainingLockoutSeconds.value = 0L
            countdownJob?.cancel()
            sessionManager.unlock()
            _isError.value = false
            _errorMessage.value = null
            onUnlockSuccess()
            _pinInput.value = ""
            _isProcessingPin.value = false
        } else {
            val lockoutSec = securityPreferences.recordFailedPinAttempt()
            _isError.value = true
            if (lockoutSec > 0L) {
                _remainingLockoutSeconds.value = lockoutSec
                startLockoutCountdown()
                _errorMessage.value = "Too many incorrect attempts. Try again in ${lockoutSec}s."
            } else {
                val attempts = securityPreferences.failedPinAttempts
                val attemptsLeft = SecurityPreferences.LOCKOUT_TIER_1_ATTEMPTS - attempts
                _errorMessage.value = if (attemptsLeft in 1..2) {
                    "Incorrect PIN. $attemptsLeft attempts left before temporary lockout."
                } else {
                    "Incorrect PIN. Try again."
                }
            }
            // Keep all 4 indicators visibly red during brief error perception
            delay(350)
            _pinInput.value = ""
            _isError.value = false
            _isProcessingPin.value = false
        }
    }

    /**
     * Completes ENTER_PIN step and transitions to CONFIRM_PIN.
     * Invoked from LaunchedEffect after all 4 indicators on Create PIN are visibly rendered.
     */
    fun completeEnterPinStep() {
        if (_pinInput.value.length != 4) return
        firstEnteredPin = _pinInput.value
        _pinInput.value = ""
        _errorMessage.value = null
        _isError.value = false
        _setupStep.value = SetupStep.CONFIRM_PIN
        _isProcessingPin.value = false
    }

    /**
     * Verifies confirmation PIN against first entered PIN.
     * Invoked from LaunchedEffect after all 4 indicators on Confirm PIN are visibly rendered.
     */
    suspend fun validateConfirmPin(onSetupComplete: () -> Unit) {
        if (_pinInput.value.length != 4 || _isProcessingPin.value) return
        _isProcessingPin.value = true
        val confirmedPin = _pinInput.value

        if (confirmedPin == firstEnteredPin) {
            securityPreferences.setPin(firstEnteredPin)
            firstEnteredPin = ""
            _pinInput.value = ""
            _isError.value = false
            _errorMessage.value = null
            _isProcessingPin.value = false

            if (isBiometricAvailable) {
                _setupStep.value = SetupStep.ENABLE_BIOMETRIC
            } else {
                sessionManager.unlock()
                onSetupComplete()
            }
        } else {
            _isError.value = true
            _errorMessage.value = "PINs do not match. Start over."
            // Keep all 4 indicators visibly red during mismatch perception
            delay(350)
            firstEnteredPin = ""
            _pinInput.value = ""
            _isError.value = false
            _setupStep.value = SetupStep.ENTER_PIN
            _isProcessingPin.value = false
        }
    }

    fun setBiometricEnabled(enabled: Boolean, onComplete: () -> Unit) {
        securityPreferences.isBiometricEnabled = enabled
        sessionManager.unlock()
        onComplete()
    }

    fun triggerBiometricPrompt(activity: FragmentActivity, onSuccess: () -> Unit) {
        if (!isBiometricAvailable || !isBiometricEnabled) return

        if (securityPreferences.isLockedOut()) {
            val remaining = securityPreferences.getRemainingLockoutSeconds()
            _errorMessage.value = "Vault is locked due to failed PIN attempts (${remaining}s remaining)."
            return
        }

        biometricAuthManager.showBiometricPrompt(
            activity = activity,
            onSuccess = {
                securityPreferences.resetFailedPinAttempts()
                _remainingLockoutSeconds.value = 0L
                countdownJob?.cancel()
                sessionManager.unlock()
                _pinInput.value = ""
                _errorMessage.value = null
                _isError.value = false
                _isProcessingPin.value = false
                onSuccess()
            },
            onError = { _, _ -> },
            onFailed = {
                _errorMessage.value = "Biometric not recognized. Use PIN."
            }
        )
    }

    fun resetState() {
        _pinInput.value = ""
        _errorMessage.value = null
        _isError.value = false
        _isProcessingPin.value = false
    }
}
