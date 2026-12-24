package com.myvault.personal.security.vault

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the in-memory authentication state and Auto Lock behavior.
 * Observes ProcessLifecycleOwner so screen rotations do NOT lock the session,
 * while leaving the app to the home screen or another app triggers the auto-lock timer.
 * Requires zero background services or workers.
 */
class SessionManager(
    private val securityPreferences: SecurityPreferences
) : DefaultLifecycleObserver {

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private var backgroundTimestamp: Long = 0L
    @Volatile
    private var isPickerActive: Boolean = false
    @Volatile
    private var pickerDismissedTimestamp: Long = 0L

    var onLockCallback: (() -> Unit)? = null

    init {
        // Register process-level lifecycle observer on the main thread
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    fun markPickerLaunched() {
        isPickerActive = true
        pickerDismissedTimestamp = 0L
    }

    fun markPickerReturned() {
        // Keep a 5-second grace window so pending or delayed lifecycle transitions
        // from external activities (such as ProcessLifecycleOwner's 700ms delayed ON_STOP)
        // do not spuriously lock out the vault session upon return.
        isPickerActive = false
        pickerDismissedTimestamp = SystemClock.elapsedRealtime()
        backgroundTimestamp = 0L
    }

    private fun isPickerTransitionActive(): Boolean {
        if (isPickerActive) return true
        if (pickerDismissedTimestamp > 0L) {
            val elapsed = SystemClock.elapsedRealtime() - pickerDismissedTimestamp
            if (elapsed < 15000L) {
                return true
            }
        }
        return false
    }

    fun unlock() {
        _isUnlocked.value = true
        backgroundTimestamp = 0L
        pickerDismissedTimestamp = 0L
    }

    fun lock() {
        _isUnlocked.value = false
        backgroundTimestamp = 0L
        isPickerActive = false
        pickerDismissedTimestamp = 0L
        try {
            onLockCallback?.invoke()
        } catch (_: Exception) {}
    }

    override fun onStart(owner: LifecycleOwner) {
        if (!_isUnlocked.value) return

        if (isPickerTransitionActive()) {
            // Returned from camera or system file picker; keep session unlocked
            backgroundTimestamp = 0L
            return
        }

        val timeout = securityPreferences.autoLockTimeoutMs
        if (timeout == SecurityPreferences.AUTO_LOCK_NEVER) {
            return
        }

        if (backgroundTimestamp > 0L) {
            val elapsed = SystemClock.elapsedRealtime() - backgroundTimestamp
            if (elapsed >= timeout) {
                lock()
            }
        }
        backgroundTimestamp = 0L
    }

    override fun onStop(owner: LifecycleOwner) {
        if (_isUnlocked.value) {
            if (isPickerTransitionActive()) {
                // Backgrounding temporarily for camera or system file picker; do not lock out user
                return
            }
            backgroundTimestamp = SystemClock.elapsedRealtime()
            if (securityPreferences.autoLockTimeoutMs == SecurityPreferences.AUTO_LOCK_IMMEDIATELY) {
                lock()
            }
        }
    }
}
