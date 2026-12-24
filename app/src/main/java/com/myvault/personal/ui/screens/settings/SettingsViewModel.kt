package com.myvault.personal.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myvault.personal.MyVaultApp
import com.myvault.personal.domain.repository.DocumentRepository
import com.myvault.personal.security.biometric.BiometricAuthManager
import com.myvault.personal.security.vault.SecurityPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel : ViewModel() {

    private val securityPreferences: SecurityPreferences = MyVaultApp.instance.securityPreferences
    private val biometricAuthManager: BiometricAuthManager = MyVaultApp.instance.biometricAuthManager
    private val documentRepository: DocumentRepository = MyVaultApp.instance.documentRepository

    val isBiometricAvailable: Boolean
        get() = biometricAuthManager.canAuthenticate()

    private val _isBiometricEnabled = MutableStateFlow(securityPreferences.isBiometricEnabled)
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _autoLockTimeout = MutableStateFlow(securityPreferences.autoLockTimeoutMs)
    val autoLockTimeout: StateFlow<Long> = _autoLockTimeout.asStateFlow()

    private val _themeMode = MutableStateFlow(securityPreferences.themeMode)
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    val documentCount: StateFlow<Int> = documentRepository.getDocumentCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalStorageUsed: StateFlow<Long> = documentRepository.getTotalStorageUsed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private val _isBackupProcessing = MutableStateFlow(false)
    val isBackupProcessing: StateFlow<Boolean> = _isBackupProcessing.asStateFlow()

    fun setBiometricEnabled(enabled: Boolean) {
        securityPreferences.isBiometricEnabled = enabled
        _isBiometricEnabled.value = enabled
    }

    fun setAutoLockTimeout(timeoutMs: Long) {
        securityPreferences.autoLockTimeoutMs = timeoutMs
        _autoLockTimeout.value = timeoutMs
    }

    fun setThemeMode(mode: String) {
        securityPreferences.themeMode = mode
        _themeMode.value = mode
    }

    fun changePin(oldPin: String, newPin: String, onResult: (Boolean, String?) -> Unit) {
        if (!securityPreferences.verifyPin(oldPin)) {
            onResult(false, "Current PIN is incorrect")
            return
        }
        if (newPin.length != 4) {
            onResult(false, "New PIN must be 4 digits")
            return
        }
        securityPreferences.setPin(newPin)
        onResult(true, null)
    }

    fun exportEncryptedBackup(password: CharArray, destinationUri: Uri, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isBackupProcessing.value = true
            val result = documentRepository.exportEncryptedBackup(password, destinationUri)
            _isBackupProcessing.value = false
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Export failed")
            }
        }
    }

    fun importEncryptedBackup(password: CharArray, sourceUri: Uri, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isBackupProcessing.value = true
            val result = documentRepository.importEncryptedBackup(password, sourceUri)
            _isBackupProcessing.value = false
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Import failed. Check password or backup format.")
            }
        }
    }
}
